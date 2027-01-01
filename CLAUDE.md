# Rice Mill ERP — Architecture and Phase Guide

## Architecture

This project is a modular monolith with a React + TypeScript + Vite frontend and a Java 21 / Spring Boot backend. MySQL 8 is the source of truth; Flyway owns all schema changes. The first implementation phase establishes the shared foundations before domain workflows are added.

## Package structure

- Backend: `backend/src/main/java/com/ricemill/{config,security,common,audit,document,period,masters,purchase,production,inventory,sales}`
- Migrations and application configuration: `backend/src/main/resources`
- Frontend app infrastructure: `frontend/src/{app,api,components,features,layout,theme,types,utils,i18n}`
- Frontend features are organized by business module and keep pages, forms, schemas, API hooks, and types together.

## Conventions and business rules

- Java packages use lowercase names; Java types use `PascalCase`; TypeScript components use `PascalCase`, hooks use `useCamelCase`, and API DTOs use explicit types.
- Controllers expose DTOs, services own business rules, and persistence entities are never serialized as API responses.
- Use `BigDecimal` for weights and money; inventory quantities use kilograms except packaging counted in pieces.
- Store timestamps in UTC; use `Asia/Kolkata` for business dates and display.
- Every business table includes `mill_id`. Document numbers are financial-year scoped and allocated in the same transaction as the document. Locked accounting periods require an explicit audited Admin override.
- Masters are soft-deleted; posted documents are reversed/cancelled, never deleted.
- Access tokens are short-lived and held in frontend memory. Refresh tokens are rotating, revocable, and sent in secure HttpOnly cookies.
- Production secrets and credentials are environment-provided. Development account seeding is permitted only in the `dev` profile.
- Frontend permission checks only control visibility; backend authorization is authoritative.
- Sales orders do not reduce stock; dispatch posting atomically reduces product stock and creates the invoice. Sales returns restore stock and retain a proportional credit-note amount.
- Sales tax is selected from effective-dated per-product rules and split by configured mill and customer GST state; missing tax rules mean no tax is applied.
- The `bootstrap-admin` profile is a one-time production account bootstrap and forces a complex password change; the `prod` profile requires secure cookies and explicit CORS origins.

## Phase 1 API surface

- `POST /api/auth/login`, `POST /api/auth/refresh`, `POST /api/auth/logout`, `GET /api/auth/me`
- `POST /api/auth/change-password` for a forced initial password change
- `GET /api/admin/roles`, `GET /api/admin/permissions`, `PUT /api/admin/roles/{code}/permissions`
- `POST /api/period-locks`
- `GET /api/dashboard/overview`

Successful endpoints use the standard `{ success, data, errorCode, message, fieldErrors, timestamp }` envelope. Errors are returned with the same shape. OpenAPI UI is available at `/swagger-ui/index.html`.

## Phase 1 scope

Project setup, configuration, Flyway foundation, authentication and permission-based roles, document-sequence and period-lock foundations, responsive application shell, design tokens, and a real-data dashboard foundation. Later phases add domain modules without rewriting completed modules.

## Phase 2 scope and API

Master records are scoped to the mill and use a `record_type` plus validated JSON attributes, with typed field rules enforced by the master service. Record codes remain unique within each mill and type, updates use optimistic versions, and delete is always soft-delete with an audit event. Master list endpoints support search, active-state filtering, type-specific filters where applicable, and bounded pagination. Product tax rules are per-product, effective-dated, and reject overlapping active date ranges. Milling configuration records distinguish production tolerances from ordered process stages.

- `GET/POST /api/masters/{type}`, `GET/PUT/DELETE /api/masters/{type}/{id}`
- `POST /api/masters/opening-balances/import/preview` accepts an Excel workbook and returns row-level validation errors without posting balances.
- `POST /api/masters/opening-balances/import/{batchId}/commit` posts only error-free previews, once, in a transaction.

Master-data access requires `MASTER_DATA_VIEW`; create/update/soft-delete requires `MASTER_DATA_MANAGE`; opening-balance imports require `OPENING_BALANCE_IMPORT`. Spreadsheet imports use columns `balanceType`, `masterType`, `masterCode`, `amount`, `direction`, `quantityKg`, `bagCount`, `pieces`, and `warehouseCode`. Product inventory is in kilograms with optional bag counts; packaging inventory is counted in pieces.

## Run and test

See `README.md` for prerequisites, local MySQL configuration, Amazon RDS production configuration, frontend/backend commands, and tests. Do not commit credentials or production secrets.
