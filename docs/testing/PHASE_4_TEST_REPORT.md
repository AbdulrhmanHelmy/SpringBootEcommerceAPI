# Phase 4 test report

## Environment

Java 21, Spring Boot 4.1.4, Maven wrapper, Flyway and real MySQL Community Server 8.4.13. The account is restricted to the disposable `ecommerce_phase1_test` schema. Schema creation is Flyway-owned and Hibernate validates it. SMTP and Cloudinary are mocked. No existing application database or external accounts were accessed.

```powershell
$env:ECOMMERCE_TEST_MYSQL_URL = 'jdbc:mysql://127.0.0.1:33367/ecommerce_phase1_test'
$env:ECOMMERCE_TEST_MYSQL_USERNAME = '<test user>'
$env:ECOMMERCE_TEST_MYSQL_PASSWORD = '<test password>'
./mvnw.cmd -B clean verify
```

Workflow tests cover concurrent last-unit checkout and coupon allocation, exact decimal results, repeated checkout key and mismatched requests, cart stock checks, concurrent cancellation and repeat refund, COD fulfillment and returns, catalog search and stock reconciliation, coupon quote and removal, customer order history and address isolation, customer disabling/session revocation and retryable image-provider cleanup. Phase 1–3 migration/authentication/architecture and contract scenarios run in the same suite.

Testcontainers is optional in this environment. Where Docker is unavailable, the identical database migration scenarios run against the disposable local MySQL instance. Payment confirmation and refunds are simulated or operator-confirmed COD records. No external gateway was contacted.

The resolved dependency graph contains 171 unique Maven JAR coordinates. An OSV querybatch on 2026-12-23 returned zero affected components. No dependency versions changed from Phase 3.

## Result

Maven clean verify ended BUILD SUCCESS with 45 discovered tests, 41 passed, 0 failures, 0 errors and 4 Docker-dependent tests skipped. Twenty-four passing tests ran against the disposable MySQL schema (7 authentication, 13 API contract and 4 migration tests). Concurrent identical checkout requests both returned 201 with the same order ID. Concurrent cancellation requests both returned 204 and restored stock and coupon usage once. The four container migration scenarios passed through the equivalent local MySQL suite.
