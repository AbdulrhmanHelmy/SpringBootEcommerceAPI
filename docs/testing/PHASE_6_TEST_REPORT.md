# Phase 6 testing and coverage

## Scope and execution

Java 21, Spring Boot 4.1.4, Maven wrapper and JaCoCo 0.8.14. The tests exercise the full application using the disposable loopback MySQL Community Server 8.4.13 database `ecommerce_phase1_test`. Its restricted account owns only the test schema. Flyway manages schema creation and Hibernate validates it; external SMTP and Cloudinary are mocked. Automatic scheduled jobs are disabled in integration tests to make delivery and lease recovery deterministic. The original application database is outside test scope.

```powershell
$env:ECOMMERCE_TEST_MYSQL_URL = 'jdbc:mysql://127.0.0.1:33367/ecommerce_phase1_test'
$env:ECOMMERCE_TEST_MYSQL_USERNAME = '<test user>'
$env:ECOMMERCE_TEST_MYSQL_PASSWORD = '<test password>'
./mvnw.cmd -B -Pcoverage clean verify
```

The `coverage` profile enforces at least 80% bundle line, instruction and branch coverage. The report is collected by the JaCoCo agent and generated in `target/site/jacoco/index.html`, with CSV and XML in the same directory. A clean run ensures that data from earlier executions cannot contribute to the result. The report includes all application packages and the Java Flyway migration; standard JaCoCo compiler/generated-code filters apply without custom application exclusions. Branch, method and instruction coverage are reported alongside line coverage.

The default `clean verify` command also produces a coverage report. When the dedicated real-MySQL database variables are absent, local integration cases are skipped. The coverage-gated command requires execution of the full suite against the disposable database. Docker Testcontainers scenarios have equivalent local real-MySQL tests when Docker is unavailable.

## Baseline

The original Phase 5 test suite was run with the coverage agent before adding Phase 6 tests. It discovered 48 tests, passed 44 and skipped 4 Docker scenarios; real-MySQL equivalents passed.

| Metric | Covered | Total | Coverage |
|---|---:|---:|---:|
| Lines | 1721 | 1928 | 89.26% |
| Instructions | 9550 | 10838 | 88.12% |
| Branches | 499 | 748 | 66.71% |
| Methods | 476 | 554 | 85.92% |

The baseline already exceeded the 80% line target. The expanded suite focuses on uncovered behavior, especially conditional domain rules and failure cases.

## Expanded verification

- Monetary rounding/overflow, cart quantity aggregation and currency-specific totals, wishlist isolation and payment method policies.
- Coupon validation, deterministic replacement locks, expiry, minimum subtotal, maximum uses, idempotency, capped discounts and audit effects.
- Complete order state matrix, payment eligibility, shipment tracking, refund and deletion guards, authorization and legacy order compatibility.
- Stock movement history, overflow, referential deletion restrictions and invalid provider responses with cleanup compensation.
- Authentication rate-limit capacity/expiry, explicit CORS allowlist and checkout idempotency header, secure account email links and neutral provider failure.
- Real MySQL concurrent first cart and wishlist mutation, rollback of mixed-currency or unavailable checkout, unique catalog identifiers and administrative endpoints, and database-level uniqueness, check and foreign-key errors with specific MySQL error codes.
- Existing authentication, notification dead-letter/lease recovery, audit/reporting, API, migration and architecture regression cases.

The test expansion exposed four correctness gaps, which were repaired at the source: CORS now permits the checkout Idempotency-Key header; negative amounts that round to zero are rejected; invalid successful image-provider metadata schedules rollback compensation; fulfillment with failed COD payment is rejected. These are covered by regression assertions.

References: [JaCoCo check configuration](https://www.jacoco.org/jacoco/trunk/doc/check-mojo.html) and [JaCoCo agent configuration](https://www.jacoco.org/jacoco/trunk/doc/prepare-agent-mojo.html).

## Final results

Maven clean verify with the coverage profile completed BUILD SUCCESS. The suite discovered 141 tests, passed 137, skipped four Docker-dependent tests and reported zero failures and zero errors. Thirty-one passing cases used the disposable MySQL database (7 authentication, 20 API contracts, 4 migration scenarios). The four equivalent local migration scenarios passed. JaCoCo checked all 144 application classes; the additional branch threshold was then checked against the same fresh execution data, and all coverage checks passed.

| Metric | Covered | Total | Final coverage |
|---|---:|---:|---:|
| Lines | 1846 | 1929 | 95.70% |
| Instructions | 10387 | 10856 | 95.68% |
| Branches | 645 | 754 | 85.54% |
| Methods | 523 | 554 | 94.40% |

### Domain coverage

| Package | Line coverage | Branch coverage |
|---|---:|---:|
| auth | 94.7% | 78.4% |
| audit | 96.3% | 66.7% |
| cart | 100.0% | 93.3% |
| catalog | 91.6% | 77.1% |
| common | 97.9% | 95.5% |
| configuration | 97.0% | 95.0% |
| notification | 97.1% | 79.2% |
| order | 98.4% | 91.8% |
| payment | 98.7% | 85.7% |
| promotion | 99.1% | 98.3% |
| reporting | 100.0% | 58.3% |
| user | 83.3% | 50.0% |
| wishlist | 100.0% | 87.5% |
| db.migration | 97.7% | 91.7% |

The application bootstrap package is included in the bundle total (33.3% line coverage). The Spring context startup test exercises application wiring. The report also identifies remaining lower branch percentages in individual modules, particularly user/reporting/audit. Every commerce domain package exceeds 80% measured line coverage. The bundle thresholds apply to line, instruction and branch coverage; no application classes were omitted from coverage analysis.

Security verification: 171 resolved application/test Maven JAR coordinates and four JaCoCo component coordinates were queried against OSV on 2026-12-23, with zero affected components returned. The packaged JAR excludes local configuration and the build-only coverage agent.
