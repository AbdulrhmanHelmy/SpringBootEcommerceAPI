# Phase 7 operations evidence

OPS-01, P1, depends on DB-01 and TEST-01. Acceptance requires a reproducible build, isolated runtime, environment separation, CI, readiness and metrics checks, dependency review, measured load and a recovery rehearsal.

Java 21, the Maven wrapper and MySQL Community Server 8.4.13 ran on loopback. Clean coverage verification passed with 143 cases, 139 passing, zero failures or errors and four Docker-only skips. The 33 real-MySQL tests covered seven authentication, 22 API contracts and four migration cases. JaCoCo measured 95.67% lines, 95.70% instructions, 85.51% branches and 94.44% methods. OSV returned zero matches for 175 Maven coordinates. Private configuration and dumps remain outside the repository.

A packaged JAR started with development fixtures on an isolated V4 database. The loopback smoke script verified readiness, customer/admin login, refresh, metrics authorization, seeded catalog, cart totals, idempotent checkout, COD collection, shipment, delivery, reports, scheduled notification, confirmed cash refund, stock reconciliation and logout. Seed tests verified repeatability and rejection of another schema.

A warm local catalog request preceded 100 public page reads by four parallel workers on the small disposable fixture. The sample took 0.925 seconds with zero failures, 108.11 requests per second, 24.51 ms median, 47.72 ms p95 and 98.09 ms maximum. These loopback measurements include HTTP and client overhead. They are a local regression baseline only.

A single-transaction dump from the disposable schema on port 33367 was restored to a second, fresh MySQL data directory and empty schema on port 33368. The restored order count (1), order value (75.00), state (RETURNED), notification count (7), product count (2) and migration version (4) matched. Existing databases were preserved. Follow the [operating procedure](../deployment/OPERATIONS_GUIDE.md).

Standalone Compose and actionlint validated the workflow and configuration. This Windows machine lacks Docker Engine and WSL. Actual container startup, Docker-specific tests and image build require hosted execution. Deployment to a live environment, external SMTP, live financial settlement and real media uploads remain outside the rehearsal.
