# FULL APPLICATION DEVELOPMENT PROMPT (v2)
## Rice Mill Management System (Rice Mill ERP)

Act as a **Senior Software Architect, UI/UX Designer, Java Full Stack Developer, Database Engineer, and QA Engineer**.

Build a complete, production-oriented **Rice Mill Management System (Rice Mill ERP)** from scratch.

The application must manage the complete rice mill business lifecycle: purchasing paddy from farmers or brokers, weighing, quality checks, storage, milling, rice and byproduct stock, sales, dispatch, payments, costing, and business reports.

Do not create only a UI demo or static dashboard. Build a functional full-stack application with a real database, backend APIs, validations, business logic, and frontend integration.

---

# 0. WORKING RULES AND LOCKED DECISIONS

## 0.1 How to work (read first)

1. Work on **ONE phase per response**. Start with Phase 1 only, then stop and wait for me to say "continue".
2. At the start, create a `CLAUDE.md` (or `AGENTS.md`) in the repository root recording architecture decisions, package structure, naming conventions, business rules, and how to run/test. Update it at the end of every phase.
3. For each phase: list the files to be created or changed, give complete code (imports, configuration, migrations, tests), and end with:
   - run instructions
   - a checklist of what is done
   - what the next phase will contain
4. Never rewrite completed modules. Only show changed files in later phases.
5. **Definition of done for each phase:** the project compiles, tests pass, migrations apply on a clean database, and I can run the phase's workflow end to end in the UI.
6. If something in this prompt is ambiguous, state your assumption in one line and continue. Do not stop to ask unless it blocks the phase.
7. Do not change existing business rules without explaining the reason.

## 0.2 Locked decisions

- **Single mill** for now, but every business table carries `mill_id` so multi-mill support can be added later. The mill selector in the UI may be hidden until then.
- **Timezone:** `Asia/Kolkata` as the configured business timezone. Store timestamps in UTC, convert for display and for "today" calculations.
- **Currency and formats:** INR (₹), Indian number grouping (lakh/crore), dates as `dd-MMM-yyyy`. Build with an i18n structure so Telugu labels can be added later. Labels are English for now.
- **Authorization:** permission-based RBAC. Seed default roles with default permissions; the Admin can edit the permissions assigned to each role.
- **Document numbering:** financial-year-wise, gapless, generated inside the same transaction as the document (example `PUR/2026-27/0001`). Financial year starts 1 April (configurable).
- **Period locking:** an Admin can close a date range. No new, edited, or backdated entries are allowed inside a closed period without an Admin override that is audited.
- **Deletion:** soft delete for masters. Posted documents are never deleted, only reversed or cancelled with authorization.
- **Stock base unit:** kilograms. Bags are tracked as a count next to weight where relevant (see 4.5 and 11).

---

# 1. TECHNOLOGY STACK

## Frontend
- React 18+ with TypeScript (strict mode), built with Vite
- React Router (nested routes, lazy-loaded feature routes with `React.lazy`)
- UI library: MUI (Material UI) with a custom theme, plus MUI X DataGrid or TanStack Table for data tables
- TanStack Query (React Query) for server state, caching, pagination, and mutations
- React Hook Form with Zod for forms and validation
- Axios with interceptors (auth header, token refresh, error handling)
- Zustand or Redux Toolkit for small client state (auth, UI preferences) only; server data stays in TanStack Query
- Recharts or Chart.js (react-chartjs-2) for charts
- date-fns for dates (with timezone handling for the mill's timezone)
- i18next for translations (English now, Telugu later)
- HTML5, CSS (CSS variables and MUI theme), responsive design
- Reusable components and custom hooks
- ESLint, Prettier, Vitest, React Testing Library, and Playwright for end-to-end tests

## Backend
- Java 21
- Spring Boot 3.3+
- Spring Web, Spring Data JPA, Hibernate
- Spring Security with JWT access tokens and refresh tokens
- Bean Validation
- REST APIs
- Lombok where appropriate, MapStruct for mapping
- Maven
- Apache POI (Excel export) and OpenPDF or similar (PDF export)

## Database
- MySQL 8
- Flyway database migrations
- Proper primary keys and foreign keys
- Database indexes
- Transaction management
- Audit timestamps

## Development tools
- Git
- Postman collection
- Docker and Docker Compose
- Swagger/OpenAPI
- Environment-based configuration
- Testcontainers (MySQL) for integration tests

Use a modular monolithic architecture. Keep modules clearly separated so they can be extended or split in the future.

---

# 2. UI/UX DESIGN REQUIREMENTS

Create a premium, professional, modern enterprise application. It should feel like a real business ERP, not a basic admin template. Do not copy any existing website or application.

## 2.1 Design system (build this first, before screens)

Define the following as a MUI theme (`createTheme`) plus shared CSS variables for design tokens:

- **Colors:** primary deep green `#1F5C3A`; accent rice-gold `#C9A24B`; background `#F7F6F2`; surface white; text charcoal `#1E2622`; plus success, warning, danger, and info colors with accessible contrast.
- **Typography:** Inter (fallback system sans-serif); clear scale for headings, body, table text, captions.
- **Spacing:** 8px grid.
- **Shape:** 12px card radius, subtle shadows, consistent input and button heights.
- **Components:** cards, tables, buttons, forms, icons, status badges, empty states, dialogs.
- **Status colors:** one consistent mapping from status to badge color across the whole app.
- Minimal, purposeful animation only.

## 2.2 Main layout

- Left sidebar navigation (collapsible)
- Top navigation bar
- Mill selector (hidden while single-mill)
- Global search
- Notification area (low stock, pending weighments, tolerance warnings)
- User profile menu
- Breadcrumbs
- Main content area
- Responsive layout (desktop, tablet, mobile)

Sidebar modules:

1. Dashboard
2. Masters
3. Suppliers
4. Purchases
5. Weighbridge
6. Quality
7. Paddy Inventory
8. Production / Milling
9. Rice Inventory
10. Byproduct Inventory
11. Packaging Stock
12. Sales
13. Dispatch
14. Payments
15. Expenses
16. Reports
17. Users and Roles
18. Settings

Every menu item must navigate to a functional screen. Do not create buttons that do nothing. Hide menu items the user has no permission for.

## 2.3 Printing

- 80mm thermal templates for weighment slips, purchase receipts, and dispatch slips.
- A4 templates for invoices and reports.
- Print views must use the same data as the screen and be testable.

---

# 3. AUTHENTICATION AND USER MANAGEMENT

Features:
- Login, logout
- JWT access token (short-lived) and refresh token (rotating, revocable)
- Password hashing (BCrypt or Argon2)
- Password policy, account lockout after repeated failed logins, rate limiting on the login endpoint
- User management (create, edit, deactivate, reset password)
- Permission-based role-based access control
- Protected routes (React Router route wrappers that check authentication and permissions)
- Backend authorization enforced in Spring Security (method-level and endpoint-level)
- Session expiration handling in the UI
- Login history

Default roles (seeded, with editable permissions):

- **Admin:** full access, user and permission management, period locking, overrides.
- **Manager:** purchases, production, inventory, sales, reports, approvals for tolerance warnings, cancellations, and stock adjustments.
- **Weighbridge Operator:** vehicle weighment and related records.
- **Storekeeper:** stock movements, warehouses, inventory, packaging stock.
- **Accountant:** invoices, payments, expenses, financial reports.
- **Sales User:** customers, sales orders, dispatch, customer receipts.

Permissions are defined per module and action (for example `PURCHASE_CREATE`, `PURCHASE_CANCEL`, `STOCK_ADJUST`, `PRODUCTION_COMPLETE`, `REPORT_VIEW_FINANCIAL`). Provide a screen where the Admin edits role permissions.

Do not rely only on frontend permission checks.

Never hardcode production passwords or JWT secrets. The seeded development admin account must be dev-profile only and force a password change in non-dev profiles.

---

# 4. MASTER DATA MANAGEMENT

Create master data screens with complete CRUD (soft delete), search, filter, and pagination.

## 4.1 Supplier Master

Supplier types: Farmer, Broker, Paddy Supplier, Other.

Fields: supplier code, name, type, mobile, address, village, mandal, district, state, GST number (if applicable), bank details, opening balance (with Dr/Cr indicator), active/inactive, remarks.

Features: add, edit, view, search, filter by type, purchase history, payment history, outstanding balance.

## 4.2 Broker and commission configuration

- A purchase may be linked to a **broker** in addition to the supplier (farmer).
- Commission rules per broker: per quintal, per kg, or percentage of purchase value (configurable, with default and per-broker override).
- Commission is shown on the purchase, becomes a payable to the broker, and appears in the broker commission report.
- Define clearly in the UI and API who is paid for the paddy (farmer or broker) and who is paid the commission.

## 4.3 Customer Master

Fields: customer code, name, mobile, address, state, GST number, customer type, opening balance (Dr/Cr), credit limit, payment terms, active/inactive.

Features: purchase history, invoice history, outstanding amount, payment history. Warn or block when the credit limit is exceeded (configurable).

## 4.4 Product Master

Products: Paddy, Rice (multiple grades and varieties), Rice Husk / Vooka, Rice Bran / Tavudu, Broken Rice, other byproducts, packaging materials (see 4.5).

Fields: product code, name, category, unit of measurement, **HSN code**, tax rate configuration, opening stock, minimum stock level, default storage location, active status.

Units: kilograms, quintals, metric tons, bags.

- Internal stock unit is kilograms. Convert on entry and display.
- 1 quintal = 100 kg, 1 metric ton = 1,000 kg.
- **Bag weight is configurable** per product or packaging type (for example 25 kg, 26 kg, 50 kg, 75 kg). Never assume one bag weight.

## 4.5 Packaging materials

- Track gunny bags, PP bags, and other packaging as stock items counted in **pieces**, not kilograms.
- Movements: purchase, issue to packing or milling, return, adjustment, wastage.
- For rice stock, record **bag count and bag type** next to weight, so a user can see how many bags of a given size are in stock.
- Packaging consumption can be linked to a production batch or dispatch.

## 4.6 Warehouse Master

Types: Paddy Godown, Paddy Yard, Rice Godown, Rice Bag Storage, Husk Storage, Bran Storage, Dispatch Area, Packaging Store.

Fields: code, name, type, capacity, location, active status.

Track stock separately by product and warehouse. Warn when a warehouse capacity would be exceeded.

## 4.7 Other masters

- Vehicle master (own and third-party vehicles; vehicle number validation)
- Product grade master
- Paddy variety master
- Machine and production line master
- Milling configuration (tolerances, process stages)
- Expense category
- Payment mode
- Unit conversion master
- Purchase charge types (hamali, market fee, transport, other) with configurable rates and who bears them
- Bag and gunny deduction rules
- Tax rules (see section 13)

---

# 5. PURCHASE MANAGEMENT

The mill purchases paddy from farmers and brokers. Create a complete purchase workflow.

## 5.1 Purchase entry

Fields: purchase number, purchase date, supplier, supplier type, broker (optional), paddy variety, vehicle number, driver name, driver mobile, expected quantity, purchase rate, rate unit, quality details, remarks.

**Rate units supported:** per quintal, per kg, per bag (with configurable bag weight, for example 75 kg).

Purchase items: support more than one paddy variety or line per purchase through `purchase_items`.

Features: create, edit (draft only), view details, search, filter by supplier and date, print purchase receipt, track status.

## 5.2 Purchase state machine

Statuses and the only allowed order:

```
Draft
 → Vehicle Arrived
 → First Weighment Done
 → Quality Inspected
 → Accepted  (or Rejected)
 → Unloaded
 → Second Weighment Done  (final net weight known)
 → Completed

Cancelled: allowed only before Completed, and with authorization once any stock has been posted.
```

- Define allowed transitions in code (a state machine) and reject all others with a clear error.
- If the vehicle is weighed empty first, the sequence adapts, but the purchase may only move to Accepted after quality inspection, and only to Completed after both weighments.
- A **Rejected** purchase creates no stock and records the reason.
- A Completed purchase must have all required weighment and acceptance information.

## 5.3 Payable calculation

```
Payable = final net weight (after configured bag/gunny and quality weight deductions) × rate
          + chargeable purchase charges (hamali, market fee, etc.)
          - deductions
```

- The payable is based on **final net weight**, never on the expected quantity.
- Show the full calculation breakdown on the purchase screen and receipt.
- All deductions and charges are rule-driven by configuration. Do not invent deduction values.

---

# 6. WEIGHBRIDGE MANAGEMENT

This is one of the most important modules. Every paddy vehicle is tracked using gross weight, tare weight, and net weight.

## 6.1 Vehicle weighment workflow

1. Vehicle arrives at the mill.
2. First weighment is recorded.
3. Second weighment is recorded.
4. Net paddy weight is calculated.

Support both sequences:
- Loaded vehicle first, empty vehicle second
- Empty vehicle first, loaded vehicle second

## 6.2 Fields

Weighment number, purchase reference, vehicle number, supplier, first weight, first weight type, first weighment date/time, second weight, second weight type, second weighment date/time, gross weight, tare weight, net weight, weighbridge operator, remarks.

Calculation: `Net Weight = Gross Weight - Tare Weight`

Example: gross 18,500 kg, tare 6,500 kg, net 12,000 kg. Display the result in kilograms, quintals, and metric tons.

## 6.3 Validations

- Gross weight cannot be less than tare weight.
- Net weight cannot be negative.
- A completed weighment cannot be duplicated.
- Vehicle number is required.
- Purchase reference must be valid and in the correct status.
- Completed weighments are auditable.
- Any weight modification requires a reason and is written to the audit log with old and new values.
- Warn if a vehicle's tare differs significantly from its previously recorded tare (configurable threshold).

## 6.4 Screen

Vehicle entry table, pending weighment list, completed weighment list, weight entry form, live calculation display, print weighment slip, search by vehicle number and supplier, date filters.

Implement manual entry first. Design a separate `WeighbridgeAdapter` interface (with a manual implementation) so hardware integration can be added later without changing business logic.

---

# 7. QUALITY CONTROL

Fields: purchase reference, supplier, vehicle number, paddy variety, moisture %, foreign material %, damaged grain %, quality grade, inspection date, inspector, remarks.

Features:
- Record inspection
- Accept or reject paddy
- Quality-based rate adjustment and/or weight deduction
- Quality report
- Quality tracking by supplier and by paddy lot

**Quality deduction rules are configurable.** The manager defines the rules (for example moisture bands and the rate or weight deduction for each). Do not invent default deduction values. If no rule matches, no deduction is applied and the user is shown that clearly.

---

# 8. PADDY INVENTORY MANAGEMENT

After weighment and acceptance, paddy is unloaded into a godown. Create a paddy lot for each accepted purchase.

## 8.1 Paddy lot fields

Lot number, purchase number, supplier, paddy variety, received date, received quantity, warehouse, quality grade, moisture %, available quantity, reserved quantity, consumed quantity, lot status.

## 8.2 Stock movement workflow

- **Purchase completed:** increase paddy stock (using final net weight).
- **Transfer:** reduce source warehouse and increase destination warehouse atomically.
- **Issue for milling:** reduce available paddy, create a production consumption transaction.
- **Purchase cancelled:** reverse inventory only if the lot has not been consumed or used. If used, require an authorized correction workflow.

## 8.3 Features

Stock by product, warehouse, and lot; movement history; opening stock; stock transfer; stock adjustment (reason required); stock reconciliation; minimum stock alerts; inventory valuation; stock ledger.

Optional configurable **paddy storage shrinkage/drying loss** recorded as a controlled adjustment, never silently.

Maintain a transaction-based stock ledger. Never update inventory only by overwriting a quantity without recording the corresponding transaction.

---

# 9. PRODUCTION / MILLING MANAGEMENT

Records how paddy is converted into rice and byproducts. Create a production batch for each milling operation.

## 9.1 Batch fields

Batch number, production date, paddy lot, paddy variety, paddy input quantity, input warehouse, production line, machine, operator, output warehouse, start time, end time, remarks, status.

## 9.2 Workflow

1. Select paddy lot.
2. Check available paddy stock.
3. Enter quantity to issue.
4. Validate against available quantity.
5. Create batch.
6. Record paddy consumption.
7. Record rice output (with grade, bag count, bag type).
8. Record husk output.
9. Record bran output.
10. Record broken rice output.
11. Record other byproducts.
12. Record packaging consumed.
13. Record process loss.
14. Calculate yield and mass balance.
15. Complete the batch (authorized review if outside tolerance).
16. Update product inventories.
17. Calculate batch cost (see 9.5).
18. Generate production report.

Output categories: Rice, Rice Husk / Vooka, Rice Bran / Tavudu, Broken Rice, other byproducts, process loss.

**Do not assume fixed production percentages.** The operator enters measured output weights.

## 9.3 Calculations

```
Total Output          = Rice + Husk + Bran + Broken Rice + Other Outputs
Mass Balance Diff     = Paddy Input - (Total Output + Process Loss)
Rice Yield %          = Rice Output / Paddy Input × 100
Byproduct Yield %     = Total Byproduct Output / Paddy Input × 100
Process Loss %        = Process Loss / Paddy Input × 100
```

Example: input 10,000 kg; rice 6,500; husk 2,000; bran 800; broken 400; process loss 300; total 10,000; difference 0.

Display: input, rice, husk, bran, broken rice, other, process loss, total output, difference, rice yield, byproduct yield, loss %.

**Tolerance:** configurable. If the mass balance difference exceeds the tolerance, show a warning and require an authorized user (Manager or Admin) to review and record a reason before completing the batch. Do not silently adjust quantities to force a balance.

## 9.4 Features

Batch creation, editing before completion, completion, cancellation with reversal, consumption history, output history, batch traceability, production reports, yield comparison, machine-wise production, daily production summary.

## 9.5 Batch costing

- **Valuation method:** weighted average cost per product per warehouse.
- **Batch cost** = paddy cost (from the consumed lot) + allocated expenses (electricity, labour, packaging, other) assigned to the batch.
- **Allocation of cost to outputs** uses a configurable method: by weight, or by net realisable value. Default is by weight, and the chosen method is shown on the batch.
- Show **profit per batch** once outputs are sold or valued.
- Costing must be reproducible from ledger data.

---

# 10. RICE INVENTORY

Every production batch creates rice stock transactions.

Fields: product, production batch, grade, warehouse, quantity (kg), bag count, bag type, unit, available, reserved, sold, movement history.

Features: stock by grade, warehouse, and batch; transfers; adjustments; ledger; minimum stock alerts; valuation.

Support multiple rice grades and varieties (for example raw rice, boiled rice, Sona Masuri, other configurable varieties). **Do not hardcode product names.**

---

# 11. BYPRODUCT INVENTORY

Track byproducts independently, each with its own stock ledger.

- **Rice Husk / Vooka** and **Rice Bran / Tavudu**: product, production batch, warehouse, quantity, available, sold, remaining.
- Features: stock, sales, warehouse, movement, pricing, reports.

Byproducts must not be included in rice stock.

---

# 12. SALES MANAGEMENT

## 12.1 Sales order

Fields: order number, customer, order date, product, grade, quantity, rate, discount, tax, total, payment terms, delivery date, remarks.

Supports sale of rice, broken rice, husk, bran, and other byproducts.

## 12.2 Workflow

1. Select customer (check credit limit).
2. Select product and grade.
3. Check available stock.
4. Enter quantity and selling rate.
5. Calculate subtotal, discount, tax, total.
6. Create sales order.
7. Reserve stock only if the configured reservation rule requires it.
8. Create dispatch.
9. Record actual dispatched quantity.
10. Reduce stock on completed dispatch.
11. Generate invoice.
12. Record payment.
13. Update customer outstanding.

Features: sales order, invoice, sales return, cancellation, outstanding, product-wise and customer-wise sales, history, print and PDF invoice, reports.

Stock must not be reduced because a draft sales order is created. Stock is reduced only at confirmed dispatch posting. Reservation behavior is a configurable business rule.

## 12.3 GST and tax

- HSN code per product, shown on the invoice.
- Tax rates are **configurable per product with effective dates**. Do not hardcode rates, because rates and exemptions for rice and byproducts can differ and can change.
- CGST + SGST for intra-state sales and IGST for inter-state sales, decided by the mill's state and the customer's state.
- Invoice rounding (round-off line).
- Customer GSTIN validation (format check).
- Farmer purchases are usually from unregistered suppliers. Make the purchase tax treatment **configurable** per supplier type and do not assume a rule.
- Record e-way bill number on the dispatch (manual field for now; no integration).
- This is operational tax support, not a replacement for statutory GST filing.

---

# 13. DISPATCH MANAGEMENT

Fields: dispatch number, sales order, invoice, customer, vehicle number, driver, product, warehouse, loading date, loaded quantity, gross weight, tare weight, net dispatched weight, e-way bill number, remarks.

Workflow:
1. Select sales order.
2. Select available stock.
3. Select vehicle.
4. Record loading.
5. Record weighbridge details (reusing the weighbridge adapter).
6. Calculate actual dispatch quantity.
7. Validate available stock.
8. Complete dispatch.
9. Reduce stock.
10. Generate dispatch slip.

Allow multiple products in one vehicle. Maintain dispatch history. A completed dispatch cannot be edited directly.

---

# 14. PAYMENTS AND ACCOUNTING

Implement basic operational accounting.

## 14.1 Supplier payments

Fields: payment number, supplier, date, amount, mode, reference number, purchase reference, remarks.
Modes: Cash, Bank transfer, UPI, Cheque, Other.
Features: advance payment, purchase payment, partial payment, outstanding, history.

## 14.2 Broker commission payments

Payments of commission to brokers, linked to the purchases that generated it.

## 14.3 Customer receipts

Fields: receipt number, customer, date, amount, mode, reference number, invoice reference, remarks.
Features: advance receipt, invoice payment, partial payment, outstanding, history.

## 14.4 Expenses

Categories: Electricity, Labor, Transport, Maintenance, Packing materials, Machinery, Other.
Fields: expense number, date, category, amount, mode, vendor, description, remarks.
Expenses can optionally be allocated to a production batch for costing.

## 14.5 Calculations

```
Supplier outstanding = Purchase payable (+ opening Cr) - Supplier payments
Customer outstanding = Sales receivable (+ opening Dr) - Customer receipts
```

Maintain transaction references. Do not allow payment totals to exceed outstanding balances without a clearly supported advance-payment workflow.

Provide a **daily cash book and bank book**, and **ageing** of supplier and customer outstanding (for example 0–30, 31–60, 61–90, 90+ days).

This module is an operational accounting foundation, not a replacement for a statutory accounting system.

---

# 15. DASHBOARD

Use real database values only. No static demo values.

Cards: today's purchases, today's paddy received, today's production, rice output, husk output, bran output, total paddy stock, total rice stock, total byproduct stock, today's sales, pending dispatches, supplier outstanding, customer outstanding, low stock alerts.

Charts: daily paddy purchase trend, daily production trend, rice production trend, byproduct production trend, sales trend, stock distribution, yield trend.

Tables: recent purchases, pending weighments, recent production batches, recent sales, pending dispatches, low stock products.

Filters: Today, Yesterday, This week, This month, Custom range. "Today" uses the mill's configured timezone.

Dashboard totals must match the underlying ledger and documents.

---

# 16. REPORTS

All reports: date filters, search, sorting, **server-side pagination**, export to Excel, CSV, and PDF. All use actual backend data.

## 16.1 Must-have reports (build first)

1. Purchase report
2. Stock ledger / stock movement report
3. Production yield report
4. Sales report
5. Supplier and customer outstanding reports
6. Daily mill summary

## 16.2 Full list (Phase 8)

Purchase; supplier-wise purchase; paddy weighbridge; paddy inventory; warehouse stock; stock movement; paddy lot; production; production yield; rice production; husk production; bran production; product inventory; sales; customer-wise sales; product-wise sales; dispatch; supplier payment; customer receipt; supplier outstanding; customer outstanding; expense; daily mill summary; monthly mill summary; inventory valuation; production reconciliation.

## 16.3 Additional reports

- Batch profit and loss
- Daily cash book and bank book
- Broker commission report
- Supplier and customer ageing
- Packaging stock report
- Quality by supplier

---

# 17. DATABASE DESIGN

Create a normalized MySQL database. Entities include:

users, roles, permissions, role_permissions, refresh_tokens, login_history, suppliers, brokers (or supplier roles), customers, products, product_categories, product_grades, warehouses, vehicles, machines, paddy_varieties, purchases, purchase_items, purchase_charges, weighments, quality_inspections, quality_rules, paddy_lots, stock_transactions, stock_balances, production_batches, production_inputs, production_outputs, production_costs, process_stages, sales_orders, sales_order_items, invoices, invoice_items, tax_rules, dispatches, dispatch_items, supplier_payments, broker_commissions, customer_receipts, expenses, expense_categories, document_sequences, period_locks, audit_logs, application_settings.

Requirements:
- Primary keys, foreign keys, unique constraints
- `mill_id` on business tables
- Decimal precision for weights (for example `DECIMAL(14,3)`) and amounts (`DECIMAL(16,2)`)
- Indexes for frequently searched and joined fields
- Created and updated timestamps, created by, updated by
- Transaction status
- `version` column for optimistic locking where useful
- Soft delete flag on masters

Use `BigDecimal` for all weights and money. Never use float or double. Store quantities in the base unit and convert only for presentation or controlled input. Use Flyway migrations to create and evolve the schema.

---

# 18. INVENTORY LEDGER AND TRANSACTION RULES

This is a critical requirement.

Every stock change creates a stock transaction.

Transaction types: Opening stock, Purchase receipt, Warehouse transfer out, Warehouse transfer in, Production consumption, Production output, Sales dispatch, Sales return, Stock adjustment, Packaging issue, Packaging return, Reversal.

Each transaction contains: transaction ID, date, product, warehouse, lot or production batch, type, reference document, quantity in, quantity out, unit, bag count where relevant, created by, remarks.

**Stock balances:**
- Keep current balances in a `stock_balances` table (product + warehouse + lot as applicable), updated in the **same database transaction** as the ledger row, using pessimistic locking (`SELECT ... FOR UPDATE`) to prevent two users overselling or over-issuing the same stock.
- The ledger is the **source of truth**. Provide a reconciliation job and report that recomputes balances from the ledger and flags mismatches.

Traceability: a user must be able to answer:
- Where did this paddy come from, and which supplier provided it?
- Which weighment recorded it, and which lot was created?
- Which production batch consumed it?
- How much rice, husk, bran were produced, and where are they stored?
- How much was sold, to which customer, and what stock remains?

Rules:
- Do not delete posted transactions. Use controlled reversal transactions.
- Use database transactions so stock changes and business documents commit together.
- Prevent duplicate posting (idempotency keys or status checks).

---

# 19. RAW RICE AND BOILED RICE SUPPORT

Design so both workflows are supported.

Raw rice: paddy receipt, storage, milling, rice output, byproduct output, stock, sales.

Boiled rice: paddy receipt, storage, soaking, parboiling, drying, milling, rice output, byproduct output, stock, sales.

If the mill uses boiled rice processing, add **configurable process stages** with: stage number, stage name, input quantity, output quantity, moisture %, start time, end time, operator, remarks.

Do not force boiled-rice stages on a raw-rice-only mill. Enable stages through configuration.

---

# 20. OPTIONAL MODULE: CUSTOM MILLING (CMR)

**Disabled by default** and enabled by a setting. Build after core phases, only if I ask.

- Paddy owned by a government agency or a client (not purchased by the mill), tracked as non-owned stock separate from the mill's own stock.
- Target outturn ratio (OTR) per agreement, and actual vs target tracking per batch.
- Rice delivery tracking against the agreement, with delivery receipts.
- Milling charges receivable and byproduct entitlement rules (configurable).
- No fixed percentages or scheme rules are assumed. All values come from configuration.

---

# 21. BACKEND ARCHITECTURE

Use a clean Spring Boot structure. Suggested packages:

```
com.ricemill
  config, security, common, exception, audit,
  master, supplier, customer, purchase, weighbridge, quality,
  inventory, production, packaging, sales, tax, dispatch,
  payment, expense, costing, report, cmr (optional)
```

For each module: entity, repository, DTO, mapper, service, controller, validation, exception handling, tests.

- Use DTOs for API communication. Do not expose JPA entities.
- Global exception handler and a standard API response format (success flag, data, error code, message, field errors, timestamp).
- Pagination, sorting, filtering, validation messages, logging, transaction management.
- Swagger/OpenAPI documentation with security scheme.
- Services own business rules. Controllers stay thin.
- Use a state machine style (enum plus transition table) for Purchase, Production Batch, Sales Order, and Dispatch statuses.

---

# 22. FRONTEND ARCHITECTURE

Organize by features (React + TypeScript + Vite):

```
src/
  app/            (app shell, providers, router, theme, query client)
  api/            (axios instance, interceptors, typed API clients per module)
  components/     (shared reusable components)
  hooks/          (shared custom hooks)
  layout/         (sidebar, top bar, breadcrumbs, page layout)
  features/
    auth, dashboard, masters, suppliers, customers, purchases,
    weighbridge, quality, inventory, production, packaging,
    sales, dispatch, payments, expenses, reports, settings
  utils/          (unit conversion, weight and money helpers, formatters)
  types/          (shared TypeScript types matching backend DTOs)
  i18n/
```

Each feature folder contains its pages, components, hooks (TanStack Query hooks such as `usePurchases`, `useCreatePurchase`), Zod schemas, and types.

Reusable components: page header, data table (server-side pagination, sorting, filtering), search, filter panel, form field wrappers (React Hook Form + MUI), confirmation dialog, status badge, loading indicator (skeletons), empty state, error state, error boundary, date range picker, stock summary card, weight calculator (kg/quintal/ton), print view.

Use:
- React Hook Form with Zod validation schemas that mirror backend rules
- Axios interceptors: attach access token, refresh on 401 once (queue concurrent requests), redirect to login on refresh failure
- Route guards: `ProtectedRoute` and `RequirePermission` wrappers, plus a `usePermission` hook to hide menu items and actions
- Access token kept in memory; refresh token stored per the secure approach documented in `CLAUDE.md` (prefer an httpOnly cookie if the backend supports it). Do not store tokens in `localStorage` without explaining the trade-off.
- TanStack Query for loading, error, and retry states, and cache invalidation after mutations (for example, invalidate stock queries after a dispatch completes)
- Snackbar notifications, confirmation dialogs for destructive or posting actions
- Lazy-loaded routes and code splitting per feature
- Typed API layer. Generate or hand-write TypeScript types that match the backend OpenAPI schema, and keep them in sync.
- Environment configuration through Vite env variables (`VITE_API_BASE_URL`), never hardcoded URLs

All screens responsive and keyboard accessible.

---

# 23. SECURITY AND AUDITING

Implement: JWT authentication, password hashing, permission-based authorization, input validation, SQL injection prevention (ORM and parameterized queries), CORS configuration, secure environment configuration, audit logs, login history, transaction history.

Audit critical actions: purchase creation and modification, weighment completion and modification, stock adjustment, production completion, invoice creation, dispatch completion, payment recording, cancellation, reversal, period lock changes, permission changes.

Audit record: user, action, entity, entity ID, timestamp, previous values, new values, reason.

Never hardcode production passwords, JWT secrets, or database credentials.

---

# 24. VALIDATION AND BUSINESS RULES

1. Net weight cannot be negative.
2. Stock cannot be issued beyond available stock.
3. Production input cannot exceed available paddy stock.
4. Sales dispatch cannot exceed available stock.
5. A completed production batch cannot be edited directly.
6. A completed dispatch cannot be edited directly.
7. A posted payment cannot be silently deleted.
8. Stock adjustments require a reason.
9. Cancellation of posted transactions requires authorization.
10. Duplicate invoices must be prevented.
11. Duplicate purchase posting must be prevented.
12. Warehouse transfers update both warehouses atomically.
13. Stock is tracked by product and warehouse.
14. Rice and each byproduct are recorded separately in production output.
15. All weight calculations use one consistent unit.
16. Business dates use the mill's configured timezone.
17. Monetary values use decimal arithmetic.
18. Every stock change has a reference transaction.
19. Reports respect date filters.
20. Dashboard totals match underlying transactions.
21. No entry is allowed inside a locked period without an audited Admin override.
22. Document numbers are unique and gapless within a financial year.
23. Purchase payable is based on final net weight, never expected quantity.
24. Concurrent stock operations are protected by locking so stock can never go negative through a race.

---

# 25. TESTING

Backend: JUnit 5, Mockito, Spring Boot Test, and **Testcontainers with MySQL** (do not use H2 for integration tests, to avoid dialect differences).

Test: login and refresh, lockout, supplier creation, purchase creation and state transitions, weighbridge calculation, net weight validation, quality deductions, paddy receipt, stock transfer, production consumption and output, mass balance and tolerance, batch costing, sales order, GST calculation (CGST/SGST vs IGST), dispatch and stock reduction, payment, outstanding calculation, document numbering under concurrency, period lock, concurrent stock issue (no negative stock), transaction rollback, authorization per role.

Frontend: Vitest and React Testing Library for important forms and calculations (weight calculator, unit conversion, mass balance display, payable breakdown), plus Playwright end-to-end tests for login, purchase to weighment, and production completion.

End-to-end workflow test:

Supplier → Purchase → Weighbridge → Quality → Paddy Stock → Production → Rice/Byproduct Stock → Sales → Dispatch → Payment → Reports

---

# 26. SAMPLE DATA AND IMPORT

- Optional **development-only** seed data: suppliers, customers, products, warehouses, vehicles, users, opening stock. Clearly label it as development/demo data and load it only under the `dev` profile.
- Do not use sample data in production. No fake dashboard numbers once real data exists.
- **Excel import** for opening balances: suppliers, customers, and opening stock, with a validation preview and an error report before commit.

---

# 27. DEPLOYMENT

Provide: backend Dockerfile, frontend Dockerfile (multi-stage Vite build, served by nginx with SPA fallback to `index.html`), Docker Compose with MySQL, environment configuration, Flyway migrations, startup instructions, database setup, local development guide, production deployment guide, and a README.

Environment variables: database URL, username, password, JWT secret, CORS origins, application profile, business timezone. Frontend: `VITE_API_BASE_URL` (injected at build time or through a runtime config file served by nginx).

Also: health checks (Spring Actuator), a **nightly MySQL backup** script or container with retention and a documented restore procedure.

---

# 28. DEVELOPMENT EXECUTION PLAN

Build in phases, **one phase per response**.

**Phase 1: Foundation**
Project setup, `CLAUDE.md`, database configuration, Flyway, authentication (access and refresh tokens), permission-based roles, document numbering and period lock foundations, layout, design system, dashboard foundation.

**Phase 2: Masters**
Supplier and broker, customer, product (HSN, bag weights), packaging materials, warehouse, vehicle, machine, paddy variety, grades, charge types, deduction rules, Excel import for opening balances.

**Phase 3: Purchase and weighbridge**
Purchase entry and state machine, vehicle entry, weighment, quality inspection and rules, payable calculation, purchase completion, paddy lot creation, paddy stock ledger and balances.

**Phase 4: Production**
Batch, paddy consumption, rice/husk/bran/broken/other output, packaging consumption, mass balance and tolerance review, batch costing, production reports.

**Phase 5: Inventory**
Rice stock, byproduct stock, packaging stock, warehouse transfers, adjustments, reconciliation, inventory ledger screens.

**Phase 6: Sales and dispatch**
Sales order, GST invoice, dispatch with weighbridge, e-way bill field, stock reduction, sales returns.

**Phase 7: Payments**
Supplier payments, broker commission, customer receipts, expenses, outstanding balances, cash book, ageing.

**Phase 8: Reports**
Must-have reports first, then the full list, then additional reports, with Excel/CSV/PDF export.

**Phase 9: Finalization**
Testing, UI refinement, security review, backups, deployment, documentation.

**Optional Phase 10:** Custom Milling (CMR) module.

---

# 29. IMPORTANT INSTRUCTIONS FOR THE AI DEVELOPER

1. Analyze the requirements, then confirm the architecture in `CLAUDE.md`.
2. Create the database schema through Flyway migrations.
3. Build backend and frontend together, phase by phase, and connect them.
4. Run tests, fix errors, and report results honestly. If something fails or is not finished, say so.
5. Document how to run the project after every phase.

Do not generate only a plan. Start building the actual application.

For each phase:
- list files created or changed
- generate complete code with imports and configuration
- include database migrations, API endpoints, frontend integration, validation, tests, and run instructions
- finish with the checklist and the next phase

Do not use:
- placeholder implementations
- fake API responses
- hardcoded dashboard values
- empty event handlers
- incomplete CRUD
- missing database relationships
- unexplained TODOs

If a phase is too large for one response, split it into clearly named parts (for example 3A, 3B) and continue from the existing codebase without rewriting completed modules.

Before implementing a feature, verify that it integrates with the existing architecture.

At the end of the final phase, provide: complete project folder structure, database schema, API documentation, frontend routes, setup instructions, test instructions, and deployment instructions.

The final application must be a usable Rice Mill ERP, not just a dashboard design.

**Begin now with Phase 1 only: `CLAUDE.md`, architecture, database schema foundation, project setup, authentication, permission-based roles, and the premium responsive application layout. Then stop and wait for me to say "continue".**
