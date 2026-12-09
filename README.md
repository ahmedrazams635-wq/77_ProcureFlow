# ProcureFlow

Enterprise procurement and supplier management: requisition → approval → purchase order → goods receipt → invoice matching → reporting.

**Stack:** Angular 18 · TypeScript · RxJS · Java 21 · Spring Boot 3.3 · Spring Security + JWT · JPA/Hibernate · PostgreSQL 16 · Flyway · Docker · GitHub Actions

> Verification status: see [PROJECT_REPORT.md](PROJECT_REPORT.md). The Spring Boot and Angular builds have not yet been run.

## Architecture

```
Browser ── nginx (Angular SPA) ──/api/v1──> Spring Boot modular monolith ──> PostgreSQL
```

| Backend package | Responsibility |
|---|---|
| `domain` | Framework-free rules: approval chain, access policy, totals, three-way match, receipts, CSV, PDF, upload checks |
| `user`, `security` | Login, rotating refresh tokens, users, departments |
| `supplier` | Registration, verification workflow, contacts, documents, history |
| `requisition` | Requisitions, budget control, multi-level approvals |
| `order` | Purchase orders, lifecycle, PDF, goods receipts |
| `inventory` | Stock levels and movement history |
| `invoice` | Invoices and three-way matching |
| `report` | Scoped, cached SQL reports and CSV export |
| `activity` | Audit trail and background notifications |

Frontend: `core/` (auth, interceptor, guards, API, state), `shared/` (table, pager, badge, detail base), `features/` (lazy-loaded screens).

## Business rules

- Approval levels: department manager; plus procurement manager from 5,000; plus administrator from 50,000. Nobody approves their own request.
- Submission is blocked when it exceeds the department's remaining annual budget.
- A purchase order needs an approved requisition and supplier, and may exceed the estimate by at most 10%.
- Only accepted goods count toward an order; damaged and rejected units need a reason.
- Invoices must match accepted, not yet invoiced quantities, the ordered price (±1%) and tax rate.
- "Paid" is a bookkeeping status. There is no payment or banking integration.

## Roles

| Role | Can |
|---|---|
| Administrator | Everything, including users, departments and audit log |
| Procurement Manager | Suppliers, orders, receipts, inventory, invoices, organisation reports |
| Department Manager | Own department's requisitions, approvals, orders, receipts, reports |
| Employee | Own requisitions |
| Supplier | Own profile and documents, own issued orders and invoices |

## Run with Docker

1. Copy `.env.example` to `.env` and fill in `DB_PASSWORD`, `JWT_SECRET` and `DEMO_PASSWORD`.
2. `docker compose up --build`
3. App: http://localhost:8081 · Swagger UI: http://localhost:8081/swagger-ui.html

Demo accounts (password = your `DEMO_PASSWORD`), all `@procureflow.example` unless shown: `admin`, `procurement`, `manager.it`, `employee.it`, `manager.ops`, and `supplier@contoso.example`.

In Swagger, call `POST /api/v1/auth/login`, then send the token as `Authorization: Bearer …`.

## Run for development

- Backend (JDK 21, Maven 3.9, PostgreSQL 16): set the variables from `.env.example` plus `DB_URL`/`DB_USER`, then `mvn spring-boot:run` in `backend/`.
- Frontend (Node 22): `npm install && npm start` in `frontend/` → http://localhost:4200 (proxies `/api`).

## CI

The workflow belongs at `.github/workflows/ci.yml` (it is there in the ZIP backup). If your copy has `ci.yml` in the project root instead, move it to that path before pushing.

## Tests

- `mvn verify` – JUnit 5 domain tests, Mockito service tests, Testcontainers API test (skipped without Docker).
- `npm test` – Jasmine/Karma specs.
- `npm run e2e` – Playwright workflows against the running compose stack (`DEMO_PASSWORD` set).

## Security notes

BCrypt hashes; 15-minute access token held in memory; single-use refresh token in an HttpOnly SameSite=Strict cookie, stored hashed, with reuse detection; login throttling; roles reloaded on every request; resource-level checks that answer 404 for other departments' and suppliers' records; uploads type/size/signature checked, randomly named and served only as authorised attachments; parameterised queries; CSV formula-injection protection; CSP and CORS allow-list; no secrets in the repository.

## Known limitations

Login throttling and caches are per instance. The dashboard refreshes on load, notifications every 30 s. Admin screens list up to 100 users/suppliers. No screenshots yet because the app has not been run. For a production deployment, terminate TLS in front of nginx, keep `COOKIE_SECURE=true`, leave the `demo` profile off and create the first administrator directly in the database.
