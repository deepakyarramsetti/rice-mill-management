# Rice Mill ERP

Phase 1 foundation, Phase 2 master data, Phase 3 purchase/weighbridge, Phase 4 production, Phase 5 inventory, Phase 6 sales/dispatch, Phase 7 payments/finance, Phase 8 reports (including GST preparation), and Phase 9 finalization for a modular rice mill management system.

## Prerequisites

- MySQL 8 installed locally for development and tests
- Java 21
- Maven 3.9+
- Node.js 20+ and npm

## Local services

Install and start MySQL 8 locally. Create separate `ricemill_db` and `ricemill_test` databases and grant local-only accounts access to their respective databases. Copy `.env.example` to `.env` and set local credentials; Spring Boot does not load `.env` automatically.

For a local backend run, export the corresponding values in your shell. Set `SPRING_PROFILES_ACTIVE=dev`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `DEV_ADMIN_USERNAME`, and a unique `DEV_ADMIN_PASSWORD` with at least 12 characters. The backend provides no default database username or password. If `JWT_SECRET` is omitted in the `dev` profile, the backend generates a random in-memory signing key on startup; tokens signed before a restart will no longer be valid. Other profiles require an explicit `JWT_SECRET` of at least 32 random bytes. There is no default development admin account. Then run `cd backend; mvn spring-boot:run`.

Generate a local signing secret in PowerShell with `$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`. Keep it out of source control and use a distinct secret per environment.

Frontend: `cd frontend; npm install; npm run dev`

Backend tests require `STOCK_TEST_MYSQL_URL`, `STOCK_TEST_MYSQL_USERNAME`, and `STOCK_TEST_MYSQL_PASSWORD`, pointed at the dedicated local `ricemill_test` database. The integration-test guard accepts only `localhost` or `127.0.0.1` and rejects host-routing options and database names not ending in `_test`. Flyway applies migrations; tests use their own test mill and do not clean or drop databases. Run them with `cd backend; mvn clean test`. Run frontend checks with `cd frontend; npm test` and `npm run build`.

Production uses Amazon RDS for MySQL. Set the production `DB_URL`, username, and password through the deployment environment or a secret manager, enable TLS, and never configure `STOCK_TEST_MYSQL_*` against production. The integration tests refuse any non-local database host.

Run browser-level checks against already-running local services with `cd frontend; npx playwright install chromium; npm run test:e2e`. Without credentials, this runs read-only health, sign-in redirect, and login-validation checks. Set `E2E_USERNAME` and `E2E_PASSWORD` locally to enable the authenticated checks and the cross-phase workflow in `frontend/e2e/phases.e2e.ts`; that workflow creates persistent records with a unique `E2E-` prefix in the connected database and does not clean them up. Run it only against a local development database where those writes are authorized. It skips optional CMR actions if CMR is disabled. `E2E_BASE_URL` and `E2E_API_BASE_URL` can override the default local frontend and API URLs. Phase 9 finalization has no transactional UI form; the suite checks that the API documentation endpoint is available.

Optionally set `TARE_WARNING_KG` to a positive kilogram threshold to warn when a vehicle's empty tare differs from its last completed purchase by more than that amount. If unset, tare history is not used to warn.

Flyway applies migrations automatically at backend startup. The configured development account is created only with the `dev` profile and explicitly supplied credentials. Refresh tokens are stored in HttpOnly cookies; do not put tokens in browser local storage. Set `COOKIE_SECURE=true` behind HTTPS in production; never enable the `dev` profile there.

For a first production administrator, use `SPRING_PROFILES_ACTIVE=prod,bootstrap-admin` once with `BOOTSTRAP_ADMIN_USERNAME` and a strong `BOOTSTRAP_ADMIN_PASSWORD`; sign in and complete the forced password change, then remove `bootstrap-admin` from the active profiles. The bootstrap profile does not seed demo data and does not overwrite an existing account.

## Phase 1 checklist

- [x] Establish architecture and business-rule conventions.
- [x] Add MySQL/Flyway foundation and authentication/RBAC schema.
- [x] Add backend auth, refresh-token, document-numbering, and period-lock foundations.
- [x] Add responsive application shell, theme, protected routes, login, and dashboard foundation.
- [x] Apply a clean MySQL migration and verify authentication, RBAC, refresh rotation, document numbering, and period-lock API workflows.
- [x] Type-check and production-build the frontend, and run the login form validation test.

## Phase 2 checklist

- [x] Add permission-protected supplier/broker, customer, product, packaging, warehouse, vehicle, machine, variety, grade, charge, deduction, milling-configuration, effective-dated tax-rule, expense, payment-mode, and unit-conversion masters with validation, type filters, search, pagination, audit history, and soft deletion.
- [x] Add opening-balance Excel preview and validation for supplier/customer account balances, product/warehouse stock, and piece-counted packaging balances; commit is blocked until every row is valid.
- [x] Wire the responsive master-data screen and enforce permissions in the backend.
- [x] Verify the Phase 2 Flyway migration and run backend/frontend tests and production build.

Opening-balance Excel columns (first worksheet): `balanceType`, `masterType`, `masterCode`, `amount`, `direction`, `quantityKg`, `bagCount`, `pieces`, `warehouseCode`. Use `SUPPLIER` or `CUSTOMER` balances with amount and `DR`/`CR`; product stock uses `quantityKg` and optional `bagCount`; packaging stock uses `pieces`. Stock rows require an active warehouse code. Only `.xlsx` and `.xls` files up to 5 MB are accepted.

## Phase 3: Purchase and weighbridge

- [x] Create and edit draft purchases with multiple paddy variety lines, supplier/broker, vehicle and driver details, and configured purchase charges.
- [x] Enforce the purchase state sequence from arrival through weighment, inspection, acceptance/rejection, unloading, second weighment, and completion.
- [x] Record loaded/empty vehicle weighments in either order; calculate gross, tare, and net weight and optionally warn on tare variance.
- [x] Allow audited weighment corrections before purchase completion; require a reason and recalculate net weight.
- [x] Configure non-overlapping quality deduction ranges; unmatched metrics apply no deduction.
- [x] Calculate supplier payable from final net and payable weights, configured charges, and quality deductions; create paddy lots and transaction-based stock receipts only on completion.
- [x] Add purchase, quality-rule, paddy-balance, and paddy-ledger screens/APIs with backend permission checks.
- [x] Add the filtered weighbridge register with both readings, operator names, remarks, net weights, and kg/quintal/metric-ton displays.
- [x] Include inspector and lot details in quality reporting, with optional paddy-lot filtering.
- [x] Snapshot broker commission terms on purchase completion and track the resulting broker payable separately from the supplier payable; include agreed/default rates and a filtered commission report.
- [x] Add 80 mm purchase receipt and individual weighment-slip templates.
- [x] Apply the Phase 3 migration to the local MySQL database and verify the full purchase-to-stock workflow against a running backend.
- [x] Apply the broker-commission migration and verify the weighbridge register and commission-report API against the running backend.
- [x] Run backend tests, frontend tests, and frontend production build.

Purchase workflow: create a draft at `/purchases`, mark the vehicle arrived, record loaded/empty weights in either order, enter quality measurements, then explicitly accept or reject. Accepted loads are assigned to a paddy godown/yard before the second weighment. On completion, allocate each purchase line's received weight so the total equals the weighbridge net weight. The paddy lot and stock ledger use the received net weight; configured payable deductions are applied to the financial calculation, not silently removed from stock.

Purchase charge codes selected on a draft use the configured `CHARGE_TYPE` rate basis (`FIXED`, `PER_KG`, `PER_QUINTAL`, or `PERCENTAGE`) and `borneBy` (`MILL` or `SUPPLIER`). Bag/gunny deduction rules use `PER_BAG` with unit `KG_PER_BAG` or `FIXED` with unit `KG_PER_PURCHASE`; their values are kilograms deducted from payable weight. These deductions are only applied when explicitly configured. Quality rules use percentage ranges `[minimum, maximum)` and either `RATE_PER_KG` (currency per kg) or `WEIGHT_PERCENT`.

Runtime verification on 2026-10-28: Flyway V3 and V4 applied successfully to local MySQL. Test purchase `PUR/2026-27/0001` verified a 1,002 kg stock receipt, ₹25,050 supplier payable, and audited weighment correction from 1,500 kg to 1,502 kg. A second clearly labeled test purchase, `PUR/2026-27/0002`, was completed with `TEST-BROKER-COMM-001` configured at a test-only default of ₹5 per quintal. Its 1,000 kg net receipt produced a separate ₹50 broker payable while the supplier payable remained ₹25,000; both the purchase detail and broker commission report showed the result. The weighbridge register displays both readings, operator names, and kg/quintal/metric-ton values. Commission formula tests cover per-kg, per-quintal, and percentage bases. The 80 mm receipt and weighment-slip actions/templates are implemented and build-verified; printing on a physical thermal printer has not been tested. The clearly labeled test records and test stock receipts remain in the local database.

## Phase 4: Production and milling

- [x] Create production batches from available paddy lots; issue paddy transactionally and restore it on batch cancellation.
- [x] Record measured rice, husk, bran, broken-rice, and other outputs, including product, grade, bag, and packaging details.
- [x] Calculate output yields and mass-balance difference without silently changing measured quantities.
- [x] Require a Manager/Admin review permission and reason when mass balance exceeds configured tolerance.
- [x] Record allocated electricity, labour, packaging, and other expenses; allocate batch cost by weight or NRV.
- [x] Post output inventory at weighted-average cost and record packaging consumption against piece-counted stock.
- [x] Add production register, batch detail, and production workflow UI with backend permission checks.
- [x] Add production calculation tests and compile the changed backend sources.
- [x] Run frontend tests and production build.
- [x] Apply Flyway V5 to a clean/local MySQL database and verify the batch-to-stock workflow, cancellation reversal, tolerance review, cost allocation, and packaging balances end to end.

The production workflow is available at `/production`. Configure a `MILLING_CONFIGURATION` record with `configurationType=PRODUCTION_TOLERANCE` and either `toleranceKg` or `tolerancePercent`; measured output values are never adjusted automatically. Initial product and packaging balances are carried forward from opening-balance entries. New opening-balance imports update product-kg and packaging-piece balances, and packaging opening balances are recorded in the packaging ledger. Imported product stock has no opening valuation in the workbook format, so its initial average cost is zero until valued production outputs are posted.

Runtime verification on 2026-10-30: Flyway V1-V5 applied successfully to an isolated MySQL 8.0.46 database, and a V4-to-V5 upgrade with existing opening balances was also verified. A 10,000 kg production batch posted 9,700 kg measured outputs plus 300 kg process loss with zero mass-balance difference, 65% rice yield, 32% byproduct yield, and ₹26,000 total cost including ₹1,000 expenses. Product inventory balances matched their transaction ledgers; consuming 100 packaging pieces reduced the balance from 10,000 to 9,900 and matched the packaging ledger. Exact paddy-lot depletion set the lot to `DEPLETED`; cancellation restored the lot and posted a matching reversal transaction. An out-of-tolerance batch was rejected without a review reason, then completed with an authorized reason and NRV cost allocation. The production report included completed batches. Backend tests passed (19 tests); frontend tests and the production build passed. Maven was run from the existing cached distribution because it is not on `PATH`. Phase 4 is verified; Phase 5 inventory workflows are documented below.

## Phase 5: Inventory

- [x] Add warehouse-level balances and transaction ledgers for paddy lots, rice/byproduct products, and piece-counted packaging.
- [x] Add transactional stock transfers and physical-count adjustments with document numbers, audited reasons, and locked-period enforcement.
- [x] Add filtered ledger, balance, lookup, and stock-to-ledger reconciliation APIs and the responsive inventory screen at `/inventory`.
- [x] Preserve per-warehouse paddy-lot balances when transferring stock and use the selected warehouse for production issue and cancellation reversal entries.
- [x] Apply Flyway V6 to a clean isolated MySQL database and verify transfers, adjustments, production integration, validation, and reconciliation end to end.
- [x] Run backend tests, frontend tests, and frontend production build.

Inventory API: `GET /api/inventory/lookups`, `GET /api/inventory/balances`, `GET /api/inventory/ledger`, and `GET /api/inventory/reconciliation` require `STOCK_VIEW`. `POST /api/inventory/transfers` requires `STOCK_TRANSFER`; `POST /api/inventory/adjustments` requires `STOCK_ADJUST`. Transfers and adjustments require an effective business date and reason. Product and paddy stock are measured in kilograms; packaging is counted in whole pieces. The backend validates available stock and quantity precision, records both sides of transfers, and blocks writes in locked periods unless an authorized, audited Admin override is supplied.

Runtime verification on 2026-11-04: Flyway V6 applied successfully to an isolated MySQL 8.0.46 database. Transfer and physical-count adjustment workflows passed for paddy, products, and packaging; the date-filtered inventory ledger returned all 16 expected transactions for the test business date, and reconciliation reported zero differences. Production successfully issued 100 kg from paddy lot stock transferred to warehouse 2; cancellation restored that stock with both issue and reversal ledger entries recorded at warehouse 2. Validation rejected an insufficient-stock transfer (HTTP 409), excessive decimal precision (HTTP 400), a no-variance adjustment (HTTP 409), a reversed date range (HTTP 400), and a transfer dated in a locked period (HTTP 423). Reconciliation remained clean after rejection and production cancellation. Backend tests passed (19 tests); frontend tests passed (1 test), and the production build passed. The build reports the existing Vite large-chunk advisory.

## Phase 6: Sales and dispatch

- [x] Add customer/product/warehouse lookup, available-stock-checked multi-line sales orders, credit-limit checks, and audited cancellation of undispatched orders.
- [x] Add dispatch posting with manual gross/tare weighment, e-way bill capture, stock locking and deduction, and a linked draft invoice.
- [x] Calculate CGST/SGST versus IGST from mill/customer GST states, use effective-dated product tax rules and HSN snapshots, and persist invoice round-off and tax amounts.
- [x] Edit draft rates, discounts, and remarks with audit; finalize with the current business date and allocate the invoice number once.
- [x] Cancel draft dispatches with a reason, restoring stock and order quantities; finalized invoices remain return/credit-note only.
- [x] Add invoice detail/print view and sales returns that restore stock and retain proportional taxable/tax credit amounts.
- [x] Add Phase 6 permission checks, frontend route/navigation, and tax-split unit tests.
- [x] Apply V1-V7 SQL files in order to a clean isolated MySQL 8.0.46 database and verify the resulting schema and permission seed.
- [x] Run backend tests (21 tests), frontend tests (1 test), and TypeScript/production build.
- [x] Run the Spring API and verify the complete sales-order → dispatch → invoice → return workflow against an isolated database.

Sales screens and APIs are available at `/sales` and `/api/sales`. Sales orders check stock but do not reserve or deduct it; dispatch rechecks stock under lock and is the only normal operation that reduces it. Each successful dispatch creates a draft invoice in the same transaction, without a final invoice number or date. Drafts count toward credit limits but are excluded from GST reports and outstanding balances. Permitted users can edit draft rates, discounts, and remarks; finalization recalculates tax using the finalization date and allocates the invoice number once. A draft dispatch can be cancelled with a reason, restoring stock and order quantities; posted invoices are corrected only through returns or credit/debit notes. Configure the mill's GST state in the Sales screen as Admin; customer state or a valid GSTIN determines intra-state CGST/SGST versus inter-state IGST. Per-product `TAX_RULE` records are applied by effective date; with no matching rule, the tax rate is 0%. Returns restock the original warehouse and save proportional credit-note tax amounts. Receipt allocation and outstanding balances are left for Phase 7.

Verification note (2026-11-05): The V1-V7 SQL scripts applied cleanly in order to an isolated database. Backend tests passed (21 tests); frontend tests passed (1 test), and the TypeScript check and production build passed. Maven was run from its cached distribution because it is not on `PATH`, and the executable JAR packaged successfully. An initial Java Debug launch failed and no API workflow ran during that attempt. On the subsequent Phase 7 verification run, a fresh Flyway-managed database applied V1-V8 and the Spring API became healthy. The original sales-order → dispatch → invoice workflow passed; returning 10 kg on the next unlocked business date created return `RET/2026-27/0001` with a ₹50 credit, and stock restoration was verified in the isolated database (20 kg balance). The API rejected a write dated in the locked period with HTTP 423. The later draft/finalize/cancel workflow requires separate runtime verification.

## Phase 7: Payments and finance (runtime verified)

- [x] Add supplier payments, broker commission payments, customer receipts, partial allocations, and unallocated advance reallocation with period-lock checks and audit events.
- [x] Add operating expenses with optional in-progress production-batch costing; preserve linked expense rows when batch expenses are edited.
- [x] Add supplier/customer outstanding balances, ageing buckets, cash/bank book, and finance APIs with permission checks.
- [x] Add the responsive `/finance` screen for posting payments/receipts/expenses, allocating advances, and reviewing finance reports.
- [x] Add allocation, outstanding, and ageing unit tests.
- [x] Apply V1-V8 SQL files in order to a clean isolated MySQL 8 database and verify the finance schema and permission grants.
- [x] Run the Spring API and verify payment/receipt allocation, expenses, and balance/report endpoints against the isolated database.
- [x] Run the full backend/frontend suites and production build after the Phase 7 changes.

Finance endpoints are under `/api/finance`. Payments and receipts can be posted against outstanding purchases, broker commissions, and invoices, or retained as advances and allocated later. Reports are restricted to `REPORT_VIEW_FINANCIAL`; write actions use their specific payment, receipt, or expense permission. Operational expenses linked to a batch are included in batch costing.

Verification note (2026-11-05): V1-V8 SQL scripts applied in order to isolated local MySQL 8.0.46 databases; all 48 expected tables, the V8 operational-expense link, and payment permission grants were verified. Applying V8 exposed a duplicate `EXPENSE_MANAGE` grant for Admin and Accountant; the migration now skips role-permission pairs already present. Flyway-managed startup applied all eight migrations successfully and `/actuator/health` returned `UP`. API checks covered supplier and broker payments, customer receipts, expenses, advance and partial allocations, over-allocation rejection (HTTP 409), outstanding balances, ageing, cash book, batch-linked expense preservation, and period-lock rejection (HTTP 423). The sales-return workflow also passed against this isolated database; the 10 kg return produced a ₹50 credit and restored stock. Backend tests (24), frontend tests (1), and the frontend production build passed. Lint checks were intentionally excluded from this verification.

## Phase 8: Financial reporting and exports

- [x] Add start/end date filters for supplier payments, broker payments, customer receipts, expenses, and the cash/bank book.
- [x] Add finance report totals, current supplier/customer outstanding exports, and ageing reports calculated as of the selected end date.
- [x] Add permission-gated CSV downloads for cash book, payments, receipts, expenses, outstanding balances, and ageing reports.
- [x] Prevent spreadsheet formula execution in exported text fields and expose the 1,000-row report cap before export.
- [x] Add CSV serialization tests and verify backend tests, frontend tests, TypeScript, and production build.

The finance report and export tools are available to users with `REPORT_VIEW_FINANCIAL` on `/finance`. Transaction filters are applied by the backend. Each transaction report is capped at 1,000 rows; the UI warns when a report reaches the cap so the date range can be narrowed before export. Outstanding balances are current snapshots, while ageing uses the selected report end date.

Verification note (2026-11-05): Backend clean compile and all 27 backend tests passed, including date-filter query tests for payments/receipts and reversed-range validation. Frontend tests passed (4 tests, including CSV escaping/formula-injection cases), and the TypeScript check and production build passed. The build retains the existing Vite chunk-size advisory. Phase 8 does not add a database migration; its live API/CSV-download workflow has not yet been exercised against a running server. Docker and lint were not run.

### Operational registers

- [x] Add permission-protected purchase, sales, inward, outward, and stock registers with server-side pagination and totals across the full filtered result.
- [x] Filter by India business date and applicable party, product/variety, and warehouse; omit draft/cancelled invoices from sales value totals while retaining draft invoice status in outward rows.
- [x] Export all filtered rows to formula-safe Excel and print/save all filtered rows as paginated PDF with repeated table headers.
- [x] Verify stock opening + inward - outward = closing and execute each register query against local MySQL.

The registers are available at `/registers`. Backend endpoints are `GET /api/registers/{purchases|sales|inward|outward|stock}` with matching `/{type}/export.xlsx` and `/{type}/options` endpoints. Register permissions reuse `PURCHASE_VIEW`, `SALES_VIEW`, `STOCK_VIEW`, and `DISPATCH_VIEW`; the browser print view provides PDF output.

Verification note (2027-01-01): `mvn clean test` passed (102 tests, 0 failures, 0 errors, 0 skipped) against local MySQL. The register repository integration test executed all five register queries and lookups. Frontend tests passed (13 tests); `npm run build` passed with the existing Vite chunk-size advisory.

## Phase 8 supplemental: GST reporting and return preparation

This reporting work is part of Phase 8; Phase 9 is the finalization checklist below.

- [x] Add a financial-report-permission-protected, date-filtered report for posted invoice lines and sales-return tax credits.
- [x] Include B2B/B2C classification from the invoice GSTIN snapshot, place of supply, HSN, quantity, tax rate, taxable value, CGST, SGST, IGST, and tax-inclusive line value.
- [x] Calculate net period totals across all matching rows independently of the bounded detail export.
- [x] Add GST totals and HSN-level invoice/return rows with formula-safe CSV export to the finance reporting screen.
- [x] Add backend tests for period boundaries, return-credit signs, totals, and required date filters.

The GST report is available to users with `REPORT_VIEW_FINANCIAL` on `/finance` and through `GET /api/finance/gst-report?fromDate=YYYY-MM-DD&toDate=YYYY-MM-DD`. Sales returns are shown as negative tax adjustments on their return date. Report totals cover all matching rows; detail rows are capped at 5,000, and the UI warns if the cap is reached. This is a preparation aid, not a GSTN/GSTR-1 upload file or tax-filing service. Invoice-level rounding is not allocated across HSN lines, so line totals may differ from invoice headers by the recorded round-off amount. Verify records and statutory classification before filing.

Verification note (2026-11-06): GST report service tests passed for invoice/return period filters, negative return values, net totals, and missing/reversed date ranges. The summary and detail SQL were also executed read-only against the isolated Phase 7 MySQL test database; its ₹50 invoice and ₹50 return correctly netted to zero taxable value and GST for the checked period. Frontend tests passed (4 tests), and the TypeScript check and production build passed; the build retains the existing Vite chunk-size advisory. The authenticated HTTP endpoint/CSV download and statutory GST filing were not tested.

## Optional Phase 10: Custom milling (CMR)

Custom milling is disabled by default. Set `CMR_ENABLED=true` for the backend and restart it to enable the CMR API and `/cmr` workspace; unset it or set it to `false` to disable CMR again. The backend remains authoritative for this setting and for CMR permissions.

- [x] Capture each agreement's owner snapshot, target OTR, per-quintal milling charge, and explicit client entitlement percentage for rice, husk, bran, broken rice, and other outputs.
- [x] Record client-owned paddy receipts and balances in separate CMR lots/transactions; issue and restore that stock through linked production batches without creating mill-owned paddy receipts.
- [x] Expose separate paddy and client-product stock ledgers with source batch and delivery references.
- [x] Track actual rice outturn against the agreement target per completed production batch.
- [x] Split measured CMR outputs according to the configured per-category entitlement; only the mill's share enters ordinary product inventory, while client-entitled quantities remain in separate CMR balances.
- [x] Post deliveries against client stock with delivery receipt references and maintain charge receivables, FIFO receipt allocations, and receipt records.
- [x] Add backend permission checks and a permission-gated CMR workspace.

CMR users create the agreement and configure all entitlement percentages explicitly; no scheme percentages are preset. Record the client's paddy receipt in the agreement warehouse, start its batch in the CMR workspace, then use the production workflow to record outputs and complete the batch. Completion records actual OTR from rice and broken-rice output and accrues the configured milling charge per quintal. CMR delivery posting reduces only the client's separately tracked product balance; charge receipts settle oldest outstanding batch charges first and preserve each allocation.

Verification note (2026-11-06): backend compilation and tests passed after implementation; CMR unit tests cover entitlement splits and actual OTR, and a finance query test confirms CMR charge receipts are included in the cash book. Frontend tests, TypeScript checking, and production build passed. Flyway V9 and the transactional workflow have not yet been exercised against a MySQL instance, and the authenticated HTTP workflow has not been smoke-tested. The frontend build retains the existing Vite chunk-size advisory.

## Phase 9: Finalization

- [x] Run a clean backend compile and full unit-test suite; run frontend tests, TypeScript checking, and production build.
- [x] Remove the built-in JWT signing secret and weak development-admin defaults; production still requires secure refresh cookies and explicit CORS origins.
- [x] Add an environment-driven MySQL backup script with compressed output, SHA-256 reporting, and configurable retention.
- [x] Document nightly backup scheduling and restore steps.
- [ ] Apply Flyway V9 and exercise the full CMR workflow against MySQL; authenticated HTTP workflow testing remains pending because no local MySQL instance was running during this work.
- [ ] Complete Amazon RDS production deployment guidance and Playwright end-to-end testing. Lint configuration remains outside this phase.

### Nightly MySQL backup and restore

The Windows PowerShell script at `scripts/backup-mysql.ps1` uses the MySQL 8 client `mysqldump.exe` and requires `MYSQL_DATABASE`, `DB_USERNAME`, and `DB_PASSWORD` in the process environment. Optional `MYSQL_HOST` and `MYSQL_PORT` default to `127.0.0.1:3306`. The backup user needs the database read/lock and routine/event privileges required by `mysqldump`. It writes a compressed `.sql.zip` backup under `backups/` (ignored by Git), prints its SHA-256 hash, and removes only matching Rice Mill backup archives older than the configured retention period.

Run a one-time backup from PowerShell:

```powershell
$env:MYSQL_DATABASE = 'ricemill'
$env:DB_USERNAME = 'ricemill'
$env:DB_PASSWORD = '<load from your secret store>'
.\scripts\backup-mysql.ps1 -RetentionDays 30
```

Create a Windows Task Scheduler task that runs `powershell.exe -NoProfile -ExecutionPolicy Bypass -File D:\Learning\RiceMillERP\scripts\backup-mysql.ps1` nightly. Make the required environment variables available to the task identity through your secret-management process; do not put passwords in task arguments or scripts. Copy backups off the database host and regularly verify a restore to an isolated database.

To restore, extract the selected archive to a trusted temporary directory, then run the MySQL client with the same connection settings and stream the SQL file through `cmd.exe` input redirection:

```powershell
$env:MYSQL_PWD = $env:DB_PASSWORD
cmd.exe /d /c 'mysql --host=127.0.0.1 --port=3306 --user=ricemill --database=ricemill < "D:\secure-backups\rice-mill-YYYYMMDDTHHMMSSZ.sql"'
if ($LASTEXITCODE -ne 0) { throw "MySQL restore failed with exit code $LASTEXITCODE." }
Remove-Item Env:\MYSQL_PWD
```

Restore only after confirming the destination database and backup; restoring overwrites matching schema/data. Keep the password in the environment or secret store, never in the command line.

Verification note (2026-11-06): Maven clean test passed (35 tests), frontend tests passed (4 tests), and the frontend production build passed with the existing chunk-size advisory. The backup script was syntax-checked but not run against MySQL; no local MySQL listener was available. No production deployment or restore drill was performed.
