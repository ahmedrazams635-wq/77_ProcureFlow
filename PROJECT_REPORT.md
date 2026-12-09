# ProcureFlow – Project Report

**Status: In Progress** – full source delivered; the Spring Boot and Angular builds are unverified.

## Implemented
- Authentication: login/logout, JWT access + rotating refresh tokens, five roles, user and department management, route guards, method and resource-level authorization.
- Suppliers: self-registration, contacts, validated document upload/download, verification/approval workflow, ratings and history.
- Requisitions: multi-item, budget check, edit/submit/cancel, up to three approval levels with comments and history.
- Purchase orders: generated from approved requisitions, taxes and totals, lifecycle, PDF download.
- Receiving and inventory: partial/complete receipts, damaged/rejected handling, stock levels, movements, adjustments.
- Invoices: registration, receipt links, three-way matching, re-match, approve/reject/record paid, due and overdue tracking.
- Reporting: six date-filtered reports with CSV export and a dashboard.
- Audit log, background notifications with read/unread state.
- Engineering: Flyway migrations, constraints and indexes, DTOs, validation, RFC 7807 errors, pagination/sort/search, optimistic and pessimistic locking, caching, scheduled jobs, request-id logging, health checks, Swagger, Docker Compose, GitHub Actions.

## Environment limits
The build environment had no access to Maven Central or the npm registry and no running Docker daemon. Java 21, Node 22, TypeScript and PostgreSQL 16 were available locally.

## Verified (actually executed)
| Check | Result |
|---|---|
| Schema migration and demo seed on PostgreSQL 16 | Applied cleanly (run with psql, not Flyway) |
| Six report queries, with and without department scope | 12/12 ran |
| Constraint probes (duplicate live order, over-receipt, duplicate invoice, supplier user without supplier, negative stock) | 5/5 rejected |
| Entity fields against table columns (script) | 20 entities, no missing columns |
| Domain rules compiled with javac; JUnit-style tests run through a temporary stand-in for JUnit | 12/12 passed |
| PDF output opened with pypdf in strict mode | Readable |
| All 90 Java files parsed with javac; project import check | No errors |
| Partial type check of main Java code (Lombok accessors expanded, repository interfaces stubbed, errors from missing libraries filtered out) | No errors found in project types; a planted error was detected |
| TypeScript parse, import/export and template tag balance | No problems |
| Frontend classes type-checked against minimal Angular/RxJS stubs (loose, templates excluded; run before the final list-template edit) | No errors |
| `rules.spec.ts` run with tsx and a small Jasmine stand-in | 3/3 passed |
| `docker compose config`; YAML, XML and JSON syntax | Valid |

## Not verified
- `mvn verify`: real compilation, Spring context, Hibernate schema validation, Mockito tests (3) and Testcontainers API tests (2).
- `npm install`, `ng build`, template type checking, Karma specs other than the rules spec.
- Docker image builds, running application, Playwright end-to-end tests (2), GitHub Actions run, screenshots.

The stub-based checks do not replace a compiler run with real libraries; expect possible fixes on the first build.

## Next steps
1. Move the root `ci.yml` to `.github/workflows/ci.yml` (already there in the ZIP), push to GitHub or run `docker compose up --build`.
2. Fix anything the first real build reports, then commit a `package-lock.json`.
3. Add screenshots to the README and update the tracker status.
