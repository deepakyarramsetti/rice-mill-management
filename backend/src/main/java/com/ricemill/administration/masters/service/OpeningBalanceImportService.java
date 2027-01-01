package com.ricemill.administration.masters.service;

import com.ricemill.administration.masters.dto.ImportPreview;
import com.ricemill.administration.masters.dto.ImportResult;
import com.ricemill.administration.masters.dto.ImportRow;
import com.ricemill.administration.masters.entity.ImportBatch;
import com.ricemill.administration.masters.entity.OpeningBalanceEntryEntity;
import com.ricemill.administration.masters.entity.ValidatedBalance;
import com.ricemill.administration.masters.repository.ImportBatchJpaRepository;
import com.ricemill.administration.masters.repository.MasterAuditLogJpaRepository;
import com.ricemill.administration.masters.repository.MasterRecordJpaRepository;
import com.ricemill.administration.masters.repository.OpeningBalanceEntryJpaRepository;
import com.ricemill.administration.masters.repository.PackagingStockTransactionJpaRepository;
import com.ricemill.administration.masters.repository.ProductStockTransactionJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import com.ricemill.operations.inventory.entity.PackagingBalanceKey;
import com.ricemill.operations.inventory.entity.PackagingStockBalanceEntity;
import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.repository.PackagingStockBalanceRepository;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.operations.inventory.service.StockBalanceLockService;
import org.springframework.beans.factory.annotation.Value;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OpeningBalanceImportService {
    private final long millId;
    private static final List<String> HEADERS = List.of(
        "balanceType", "masterType", "masterCode", "amount", "direction",
        "quantityKg", "bagCount", "pieces", "warehouseCode"
    );

    private final ImportBatchJpaRepository batches;
    private final OpeningBalanceEntryJpaRepository entries;
    private final MasterRecordJpaRepository masterRecords;
    private final ProductStockBalanceRepository productBalances;
    private final ProductStockTransactionJpaRepository productTransactions;
    private final PackagingStockBalanceRepository packagingBalances;
    private final PackagingStockTransactionJpaRepository packagingTransactions;
    private final MasterAuditLogJpaRepository auditLogs;
    private final UserJpaRepository users;
    private final StockBalanceLockService stockLocks;

    public OpeningBalanceImportService(ImportBatchJpaRepository batches, OpeningBalanceEntryJpaRepository entries,
                                       MasterRecordJpaRepository masterRecords,
                                       ProductStockBalanceRepository productBalances,
                                       ProductStockTransactionJpaRepository productTransactions,
                                       PackagingStockBalanceRepository packagingBalances,
                                       PackagingStockTransactionJpaRepository packagingTransactions,
                                       MasterAuditLogJpaRepository auditLogs, UserJpaRepository users,
                                       StockBalanceLockService stockLocks,
                                       @Value("${ricemill.single-mill-id:1}") long millId) {
        this.batches = batches;
        this.entries = entries;
        this.masterRecords = masterRecords;
        this.productBalances = productBalances;
        this.productTransactions = productTransactions;
        this.packagingBalances = packagingBalances;
        this.packagingTransactions = packagingTransactions;
        this.auditLogs = auditLogs;
        this.users = users;
        this.stockLocks = stockLocks;
        this.millId = millId;
    }

    @Transactional
    public ImportPreview preview(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a non-empty Excel workbook.");
        }
        String filename = StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".xlsx") && !filename.toLowerCase(Locale.ROOT).endsWith(".xls")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only .xlsx and .xls workbooks are supported.");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The workbook must be 5 MB or smaller.");
        }

        List<ImportRow> rows;
        try (var input = file.getInputStream(); var workbook = WorkbookFactory.create(input)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The workbook has no worksheet.");
            }
            var sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The first worksheet has no header row.");
            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            List<String> headers = new ArrayList<>();
            for (int column = 0; column < headerRow.getLastCellNum(); column++) {
                headers.add(formatter.formatCellValue(headerRow.getCell(column)).trim());
            }
            if (!headers.containsAll(HEADERS)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The first row must contain these columns: " + String.join(", ", HEADERS) + ".");
            }

            List<ImportRow> parsed = new ArrayList<>();
            for (int rowIndex = headerRow.getRowNum() + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isBlank(row, headers, formatter)) continue;
                parsed.add(parseRow(rowIndex + 1, row, headers, formatter));
            }
            if (parsed.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The workbook contains no balance rows.");
            rows = validateRows(parsed);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The Excel workbook could not be read.", exception);
        } catch (org.apache.poi.EncryptedDocumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password-protected workbooks are not supported.", exception);
        }

        int errorCount = (int) rows.stream().filter(row -> !row.errors().isEmpty()).count();
        int validCount = rows.size() - errorCount;
        long actorId = currentUserId();
        ImportBatch batch = batches.saveAndFlush(new ImportBatch(millId, actorId, "PREVIEWED", rows.size(),
            validCount, errorCount, rows));
        return new ImportPreview(batch.getId(), rows.size(), validCount, errorCount, rows, errorCount == 0);
    }

    @Transactional
    public ImportResult commit(long batchId) {
        long actorId = currentUserId();
        ImportBatch batch = batches.findForCommit(batchId, millId, actorId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import preview not found."));
        if (!"PREVIEWED".equals(batch.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This import has already been committed.");
        }
        if (batch.getErrorRows() > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Correct all workbook errors and upload a new preview before committing.");
        }
        List<ValidatedBalance> resolvedBalances = batch.getRows().stream().map(this::resolve).toList();
        List<ProductBalanceKey> productKeys = new ArrayList<>();
        List<PackagingBalanceKey> packagingKeys = new ArrayList<>();
        List<Long> productIds = new ArrayList<>();
        List<Long> packagingIds = new ArrayList<>();
        for (int index = 0; index < batch.getRows().size(); index++) {
            ImportRow row = batch.getRows().get(index);
            if (!"STOCK".equals(row.balanceType())) continue;
            ValidatedBalance balance = resolvedBalances.get(index);
            if ("PRODUCT".equals(row.masterType())) {
                productIds.add(balance.masterId());
                productKeys.add(new ProductBalanceKey(millId, balance.warehouseId(), balance.masterId()));
            } else if ("PACKAGING".equals(row.masterType())) {
                packagingIds.add(balance.masterId());
                packagingKeys.add(new PackagingBalanceKey(millId, balance.warehouseId(), balance.masterId()));
            }
        }
        stockLocks.lockStockMasters(millId, productIds, packagingIds);
        Map<ProductBalanceKey, ProductStockBalanceEntity> lockedProducts =
            stockLocks.lockProductBalances(millId, productKeys, true);
        Map<PackagingBalanceKey, PackagingStockBalanceEntity> lockedPackaging =
            stockLocks.lockPackagingBalances(millId, packagingKeys, true);

        for (int index = 0; index < batch.getRows().size(); index++) {
            ImportRow row = batch.getRows().get(index);
            ValidatedBalance balance = resolvedBalances.get(index);
            try {
                OpeningBalanceEntryEntity entry = entries.saveAndFlush(new OpeningBalanceEntryEntity(
                    millId, row.balanceType(), balance.masterId(), balance.warehouseId(), row.amount(),
                    row.direction(), row.quantityKg(), row.bagCount(), row.pieces(), batchId, actorId));
                Long entryId = entry.getId();
                if ("STOCK".equals(row.balanceType()) && "PRODUCT".equals(row.masterType())) {
                    ProductBalanceKey key = new ProductBalanceKey(millId, balance.warehouseId(), balance.masterId());
                    ProductStockBalanceEntity stock = lockedProducts.get(key);
                    stock.setQuantityKg(stock.getQuantityKg().add(row.quantityKg()));
                    productBalances.save(stock);
                    if (row.quantityKg().signum() > 0) {
                        productTransactions.save(new com.ricemill.administration.masters.entity.ProductStockTransactionEntity(
                            millId, balance.warehouseId(), balance.masterId(), entryId, row.quantityKg()));
                    }
                }
                if ("STOCK".equals(row.balanceType()) && "PACKAGING".equals(row.masterType())) {
                    PackagingBalanceKey key = new PackagingBalanceKey(millId, balance.warehouseId(), balance.masterId());
                    PackagingStockBalanceEntity stock = lockedPackaging.get(key);
                    stock.setPieces(stock.getPieces() + row.pieces());
                    packagingBalances.save(stock);
                    packagingTransactions.save(new com.ricemill.administration.masters.entity.PackagingStockTransactionEntity(
                        millId, balance.warehouseId(), balance.masterId(), row.pieces(), entryId, actorId));
                }
            } catch (DataIntegrityViolationException exception) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An opening balance was added for this master after the preview. Upload a fresh workbook.", exception);
            }
        }
        int updated = batches.markCommitted(batchId, millId, actorId);
        if (updated != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "The import preview is no longer available.");
        auditLogs.insertOpeningBalanceImportAudit(millId, actorId, Long.toString(batchId), batch.getRowCount());
        return new ImportResult(batchId, batch.getRowCount(), "COMMITTED");
    }

    private List<ImportRow> validateRows(List<ImportRow> rows) {
        Set<String> seen = new HashSet<>();
        List<ImportRow> validated = new ArrayList<>(rows.size());
        for (ImportRow row : rows) {
            List<String> errors = new ArrayList<>(row.errors());
            String type = normalize(row.balanceType());
            String masterType = normalize(row.masterType());
            String code = normalize(row.masterCode());
            String warehouseCode = normalize(row.warehouseCode());
            if (type == null || !Set.of("SUPPLIER", "CUSTOMER", "STOCK").contains(type)) {
                errors.add("balanceType must be SUPPLIER, CUSTOMER, or STOCK.");
            }
            if (code == null) errors.add("masterCode is required.");
            if (type != null && type.equals("SUPPLIER") && !"SUPPLIER".equals(masterType)) {
                errors.add("Supplier balances require masterType SUPPLIER.");
            }
            if (type != null && type.equals("CUSTOMER") && !"CUSTOMER".equals(masterType)) {
                errors.add("Customer balances require masterType CUSTOMER.");
            }
            if (type != null && type.equals("STOCK") && !Set.of("PRODUCT", "PACKAGING").contains(masterType)) {
                errors.add("Stock balances require masterType PRODUCT or PACKAGING.");
            }
            Long masterId = findMasterId(masterType, code);
            if (masterId == null && masterType != null && code != null
                && Set.of("SUPPLIER", "CUSTOMER", "PRODUCT", "PACKAGING").contains(masterType)) {
                errors.add("No active " + masterType.toLowerCase(Locale.ROOT) + " has this code.");
            }
            Long warehouseId = null;
            if ("STOCK".equals(type)) {
                if (warehouseCode == null) {
                    errors.add("warehouseCode is required for stock balances.");
                } else {
                    warehouseId = findMasterId("WAREHOUSE", warehouseCode);
                    if (warehouseId == null) errors.add("No active warehouse has this code.");
                }
            } else if (warehouseCode != null) {
                errors.add("warehouseCode must be blank for supplier or customer balances.");
            }
            if (type != null && (type.equals("SUPPLIER") || type.equals("CUSTOMER"))) {
                if (row.amount() == null || row.amount().signum() < 0) errors.add("amount must be zero or a positive number.");
                else if (!fitsDecimal19_4(row.amount())) errors.add("amount must fit the supported 4-decimal money range.");
                if (!Set.of("DR", "CR").contains(normalize(row.direction()))) errors.add("direction must be DR or CR.");
                if (row.quantityKg() != null || row.bagCount() != null || row.pieces() != null) {
                    errors.add("Stock quantity columns must be blank for account balances.");
                }
            } else if ("STOCK".equals(type)) {
                if (row.amount() != null || normalize(row.direction()) != null) {
                    errors.add("amount and direction must be blank for stock balances.");
                }
                if ("PRODUCT".equals(masterType)) {
                    if (row.quantityKg() == null || row.quantityKg().signum() < 0) errors.add("quantityKg is required and cannot be negative for products.");
                    else if (!fitsDecimal19_4(row.quantityKg())) errors.add("quantityKg must fit the supported 4-decimal quantity range.");
                    if (row.pieces() != null) errors.add("pieces is only used for packaging materials.");
                }
                if ("PACKAGING".equals(masterType)) {
                    if (row.pieces() == null || row.pieces() < 0) errors.add("pieces is required and cannot be negative for packaging materials.");
                    if (row.quantityKg() != null) errors.add("quantityKg is only used for products.");
                    if (row.bagCount() != null) errors.add("bagCount is only used for weighted products.");
                }
                if (row.bagCount() != null && row.bagCount() < 0) errors.add("bagCount cannot be negative.");
            }
            if (masterId != null && ("SUPPLIER".equals(type) || "CUSTOMER".equals(type) || "STOCK".equals(type))) {
                String key = type + ":" + masterId + ":" + (warehouseId == null ? 0 : warehouseId);
                if (!seen.add(key)) errors.add("This master and warehouse appear more than once in the workbook.");
                if (entries.countExisting(millId, type, masterId, warehouseId) > 0) {
                    errors.add("An opening balance is already recorded for this master and warehouse.");
                }
            }
            validated.add(new ImportRow(row.rowNumber(), type, masterType, code, row.amount(),
                normalize(row.direction()), row.quantityKg(), row.bagCount(), row.pieces(), warehouseCode,
                errors, masterId, warehouseId));
        }
        return validated;
    }

    private ValidatedBalance resolve(ImportRow row) {
        Long masterId = row.masterId() == null ? findMasterId(row.masterType(), row.masterCode()) : row.masterId();
        Long warehouseId = row.warehouseId() == null && row.warehouseCode() != null
            ? findMasterId("WAREHOUSE", row.warehouseCode()) : row.warehouseId();
        if (masterId == null || ("STOCK".equals(row.balanceType()) && warehouseId == null)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A master referenced in the preview is no longer active.");
        }
        return new ValidatedBalance(masterId, warehouseId);
    }

    private ImportRow parseRow(int rowNumber, Row row, List<String> headers, DataFormatter formatter) {
        Map<String, String> values = new java.util.HashMap<>();
        for (int column = 0; column < headers.size(); column++) {
            values.put(headers.get(column), formatter.formatCellValue(row.getCell(column)).trim());
        }
        List<String> errors = new ArrayList<>();
        BigDecimal amount = decimal(values.get("amount"), "amount", rowNumber, errors);
        BigDecimal quantityKg = decimal(values.get("quantityKg"), "quantityKg", rowNumber, errors);
        Long bagCount = wholeNumber(values.get("bagCount"), "bagCount", rowNumber, errors);
        Long pieces = wholeNumber(values.get("pieces"), "pieces", rowNumber, errors);
        return new ImportRow(rowNumber, values.get("balanceType"), values.get("masterType"), values.get("masterCode"),
            amount, values.get("direction"), quantityKg, bagCount, pieces, values.get("warehouseCode"), errors, null, null);
    }

    private boolean isBlank(Row row, List<String> headers, DataFormatter formatter) {
        for (int column = 0; column < headers.size(); column++) {
            if (!formatter.formatCellValue(row.getCell(column)).isBlank()) return false;
        }
        return true;
    }

    private BigDecimal decimal(String value, String field, int row, List<String> errors) {
        if (value == null || value.isBlank()) return null;
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            errors.add(field + " must be a valid number (row " + row + ").");
            return null;
        }
    }

    private Long wholeNumber(String value, String field, int row, List<String> errors) {
        if (value == null || value.isBlank()) return null;
        try {
            return new BigDecimal(value).toBigIntegerExact().longValueExact();
        } catch (NumberFormatException | ArithmeticException exception) {
            errors.add(field + " must be a whole number within range (row " + row + ").");
            return null;
        }
    }

    private boolean fitsDecimal19_4(BigDecimal value) {
        return value.abs().compareTo(new BigDecimal("1000000000000000")) < 0
            && value.stripTrailingZeros().scale() <= 4;
    }

    private Long findMasterId(String type, String code) {
        if (type == null || code == null || !Set.of("SUPPLIER", "CUSTOMER", "PRODUCT", "PACKAGING", "WAREHOUSE").contains(type)) {
            return null;
        }
        return masterRecords.findActiveIdByCode(millId, type, code).orElse(null);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("An authenticated user is required.");
        }
        return users.findIdByUsername(authentication.getName())
            .orElseThrow(() -> new AccessDeniedException("An active user is required."));
    }

}
