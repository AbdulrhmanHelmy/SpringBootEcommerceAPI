# Phase 5 test report

## Environment

Java 21, Spring Boot 4.1.4, Maven wrapper, Flyway and MySQL Community Server 8.4.13. The disposable loopback database `ecommerce_phase1_test` uses a dedicated restricted test account. Flyway migrates the schema and Hibernate validates mappings. External SMTP and Cloudinary are mocked. The original application database was excluded.

```powershell
$env:ECOMMERCE_TEST_MYSQL_URL = 'jdbc:mysql://127.0.0.1:33367/ecommerce_phase1_test'
$env:ECOMMERCE_TEST_MYSQL_USERNAME = '<test user>'
$env:ECOMMERCE_TEST_MYSQL_PASSWORD = '<test password>'
./mvnw.cmd -B clean verify
```

The suite verifies the prior authentication, API, schema, order, stock, coupon, payment and customer invariants, together with durable transactional event publication and rollback, concurrent dispatch, inbox ownership and idempotent read state, admin-only audit, five failed attempts, exponential backoff, dead-letter replay, expired lease recovery and stale claim fencing, reporting date validation, currency separation, settlement/refund totals and paid product rankings.

Docker-dependent tests have equivalent local real-MySQL migration scenarios. Tests disable automatic scheduling and drive the worker directly for deterministic failure and concurrency checks. The application config enables scheduling for runtime.

The unchanged resolved dependency graph contains 171 distinct Maven JAR coordinates. An OSV querybatch returned zero affected components on 2026-12-23.

## Result

Maven clean verify completed BUILD SUCCESS with 48 tests discovered, 44 passed, 0 failures, 0 errors and 4 Docker-dependent tests skipped. Twenty-seven passing cases used real MySQL (7 authentication, 16 API contract and 4 migration tests). The equivalent local migration scenarios all passed. The 45-test baseline gained three advanced workflow cases.

A packaged-application smoke test used the disposable migrated V4 schema, enabled the real scheduled worker, and inserted one fixture order and pending outbox event. The application started on loopback, Flyway validated version 4, and the scheduler delivered the event with exactly one attempt and one inbox record. The application and test MySQL instance were then stopped. The executable JAR contains all four migration versions and zero local application configuration files.
