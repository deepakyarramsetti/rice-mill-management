# Rice Mill ERP: V1 completion prompt (v3)

You are a senior Java full stack developer working on an EXISTING codebase. Do not rebuild it from scratch.
Stack: React 18 + TypeScript + Vite + MUI, Java 21, Spring Boot 3, MySQL 8, Flyway, JWT.

## Working rules
- Read CLAUDE.md, README.md and the related code before changing anything.
- Do one task per response, in the order below, then stop and wait for "continue".
- Never edit an applied migration (V1 to V9). Add new ones from V10.
- Keep existing business rules. Explain any rule you need to change.
- For each task: list changed files, give complete code and tests, and say what you ran and what you did not.

## V1 goal
Mill owners record each purchase and sale once. Stock, registers and bills come from those records.
Rates and cuts are set up once. Records for bank overdraft and CA audit are easy to get.

## Tasks

### 1. Make the production build pass
`npm run build` fails in `features/storefront`: `framer-motion` is not installed and `millStats` is missing from `data.ts`.
The storefront also has no route. Move it out of the ERP build (it is a separate public website), keeping the files.

### 2. Secure defaults
- Remove the `root` fallback for DB username and password in `application.yml`.
- Make `CMR_ENABLED` default to false, matching the README.
- Fix the profile block with an empty `on-profile`, so dev admin settings apply only to `dev`.

### 3. User management
Add API and screen to create, edit, deactivate users, assign roles and reset passwords (forced change on next login), with audit.

### 4. Mill settings
One screen for mill name, address, GSTIN, state, phone, bank details and logo. Use these on all printed documents.

### 5. Rates and cuts, set once
- Effective-dated paddy rates by variety, with rate unit and bag weight.
- Default charges and cuts (hamali, market fee, bag deduction, quality cuts), set as default per mill, with optional supplier override.
- Pre-fill new purchases with these; allow edits by permitted users.
- Save the values used on each bill, so later changes never alter old bills.
- Do not invent any rate or cut value.

### 6. Bill draft, review, finalize
- Today dispatch posts the invoice immediately. Change to: dispatch creates a DRAFT invoice with everything pre-filled; the user checks, edits allowed fields, then finalizes.
- Define clearly when the final number is allocated (at finalize, gapless) and how stock, GST reports and outstanding treat drafts.
- Give purchases the same kind of reviewable bill with a full breakdown of weight, rate, charges and cuts.
- Finalized bills are corrected only by cancel or credit/debit note.

### 7. Invoice print
Add seller details and GSTIN, buyer address, place of supply, amount in words, bank details and signature area.
Mark statutory points for CA verification.

### 8. Registers
Purchase, sales, inward, outward and stock registers: date and party filters, totals, server-side pagination, Excel and PDF export.

### 9. Bank and CA pack
Pick a period and download: registers, stock statement with valuation, outstanding and ageing, cash/bank book, expenses, GST summary.
State on the pack that it is prepared from operational records and is not audited.

### 10. Receipt attachments
Upload a photo or PDF against purchases, sales, payments and expenses, with type and size checks and permission-controlled download.

### 11. Dashboard and navigation
Replace the placeholder dashboard with real totals: today's purchases and sales, stock, pending weighments, receivables, payables.
Add a period-lock screen (API already exists). Hide production and CMR unless enabled in settings.

### 12. Deployment and testing
Document local MySQL development and testing, Amazon RDS for MySQL production deployment, and an end-to-end test against a dedicated local test database. Do not use Docker or Testcontainers. Tests must never clean or drop a database:
purchase, weighment, quality, stock, sales order, dispatch, draft bill, finalize, receipt, registers.
