param(
    [string]$BackupDirectory = (Join-Path $PSScriptRoot '..\backups'),
    [string]$MysqlDumpPath = 'mysqldump.exe',
    [ValidateRange(1, 3650)]
    [int]$RetentionDays = 30
)

$ErrorActionPreference = 'Stop'

if ([string]::IsNullOrWhiteSpace($env:MYSQL_DATABASE)) {
    throw 'MYSQL_DATABASE must identify the database to back up.'
}
if ([string]::IsNullOrWhiteSpace($env:DB_USERNAME)) {
    throw 'DB_USERNAME must identify the database backup user.'
}
if ([string]::IsNullOrWhiteSpace($env:DB_PASSWORD)) {
    throw 'DB_PASSWORD must be supplied through the environment.'
}

$mysqlHost = if ([string]::IsNullOrWhiteSpace($env:MYSQL_HOST)) { '127.0.0.1' } else { $env:MYSQL_HOST }
$mysqlPort = if ([string]::IsNullOrWhiteSpace($env:MYSQL_PORT)) { '3306' } else { $env:MYSQL_PORT }
$parsedPort = 0
if (-not [int]::TryParse($mysqlPort, [ref]$parsedPort) -or $parsedPort -lt 1 -or $parsedPort -gt 65535) {
    throw 'MYSQL_PORT must be a valid TCP port.'
}

$resolvedDump = (Get-Command $MysqlDumpPath -ErrorAction Stop).Source
$resolvedBackupDirectory = [System.IO.Path]::GetFullPath($BackupDirectory)
New-Item -ItemType Directory -Path $resolvedBackupDirectory -Force | Out-Null

$timestamp = [DateTime]::UtcNow.ToString('yyyyMMddTHHmmssZ')
$sqlPath = Join-Path $resolvedBackupDirectory "rice-mill-$timestamp.sql"
$archivePath = "$sqlPath.zip"
$previousMysqlPassword = $env:MYSQL_PWD

try {
    $env:MYSQL_PWD = $env:DB_PASSWORD
    & $resolvedDump `
        "--host=$mysqlHost" `
        "--port=$parsedPort" `
        "--user=$($env:DB_USERNAME)" `
        '--single-transaction' `
        '--routines' `
        '--triggers' `
        '--events' `
        '--hex-blob' `
        '--no-tablespaces' `
        "--result-file=$sqlPath" `
        $env:MYSQL_DATABASE

    if ($LASTEXITCODE -ne 0) {
        throw "mysqldump failed with exit code $LASTEXITCODE."
    }
    if (-not (Test-Path -LiteralPath $sqlPath) -or (Get-Item -LiteralPath $sqlPath).Length -eq 0) {
        throw 'mysqldump returned success but did not create a non-empty SQL backup.'
    }

    Compress-Archive -LiteralPath $sqlPath -DestinationPath $archivePath -CompressionLevel Optimal
    $archive = [System.IO.Compression.ZipFile]::OpenRead($archivePath)
    try {
        if ($archive.Entries.Count -ne 1 -or $archive.Entries[0].Length -eq 0) {
            throw 'The compressed backup did not contain exactly one non-empty SQL dump.'
        }
    } finally {
        $archive.Dispose()
    }
    Remove-Item -LiteralPath $sqlPath
} catch {
    if (Test-Path -LiteralPath $sqlPath) {
        Remove-Item -LiteralPath $sqlPath -Force
    }
    if (Test-Path -LiteralPath $archivePath) {
        Remove-Item -LiteralPath $archivePath -Force
    }
    throw
} finally {
    if ($null -eq $previousMysqlPassword) {
        Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
    } else {
        $env:MYSQL_PWD = $previousMysqlPassword
    }
}

$cutoff = [DateTime]::UtcNow.AddDays(-$RetentionDays)
Get-ChildItem -LiteralPath $resolvedBackupDirectory -Filter 'rice-mill-*.sql.zip' -File |
    Where-Object { $_.LastWriteTimeUtc -lt $cutoff } |
    Remove-Item -Force

$hash = (Get-FileHash -LiteralPath $archivePath -Algorithm SHA256).Hash
Write-Output "Backup created: $archivePath"
Write-Output "SHA256: $hash"
