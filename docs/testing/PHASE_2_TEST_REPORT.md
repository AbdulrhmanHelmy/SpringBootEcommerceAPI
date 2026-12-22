# Phase 2 test report

## Environment

Date: 2026-12-22. Java 21.0.13.1, Maven wrapper 3.9.11, Spring Boot 4.1.4, MySQL Community Server 8.4.13. The disposable loopback MySQL distribution created for Phase 1 was restarted for these tests. The account was restricted to the dedicated test database ecommerce_phase1_test. The existing application database and external mail/image credentials were excluded.

The final Maven clean verify command executes context, unit, architecture and contract tests with the test-only profile. The integration tests use real MySQL with create-drop schema management, Open Session in View disabled, MockMvc and mocked external SMTP/Cloudinary services. Each integration context is closed after its class to avoid sharing the generated schema.

## Test coverage by suite

| Suite | Scope |
|---|---|
| ArchitectureTest | Controller boundaries, shared-code isolation, domain/auth separation and repository ownership |
| AuthenticationIntegrationTest | Existing Phase 1 registration, verification, refresh, recovery, authorization, expiry and concurrency cases on Spring Boot 4 |
| Jwt utility/filter, rate limiter, serialization | Existing token and sensitive-data regression checks |
| ApiContractIntegrationTest | Catalog, validation/error/correlation, versioned security, paging, cart/wishlist, coupon, checkout, admin orders, payment ownership, multipart validation/provider responses and OpenAPI |
| ImageResponseTest | Safe mapping of legacy image delivery URLs |
| ApiExceptionHandlerTest | Neutral unexpected server errors |
| ECommerceApiApplicationTests | Isolated application context |

The full integration suite is opt-in using the same exact test-only URL and environment variables documented in [Phase 1 test report](TEST_REPORT.md). For example:

```powershell
$env:ECOMMERCE_TEST_MYSQL_URL = 'jdbc:mysql://127.0.0.1:33367/ecommerce_phase1_test'
$env:ECOMMERCE_TEST_MYSQL_USERNAME = '<test user>'
$env:ECOMMERCE_TEST_MYSQL_PASSWORD = '<test password>'
./mvnw.cmd -B clean verify
```

Without that disposable database configuration, the two integration classes are skipped. Do not point create-drop at an existing valuable database. Coverage percentages, query counts, performance and provider API calls are not measured in this phase. The real legacy schema has not been inspected; Phase 3 owns the migration and Testcontainers setup.


## Final executed results

| Suite | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| ArchitectureTest | 4 | 0 | 0 | 0 |
| AccountRateLimiterTest | 2 | 0 | 0 | 0 |
| AuthenticationIntegrationTest | 7 | 0 | 0 | 0 |
| JWTFilterTest | 2 | 0 | 0 | 0 |
| JWTUtilTest | 4 | 0 | 0 | 0 |
| SerializationTest | 2 | 0 | 0 | 0 |
| ImageResponseTest | 1 | 0 | 0 | 0 |
| ApiExceptionHandlerTest | 1 | 0 | 0 | 0 |
| ApiContractIntegrationTest | 5 | 0 | 0 | 0 |
| ECommerceApiApplicationTests | 1 | 0 | 0 | 0 |
| Total | 29 | 0 | 0 | 0 |

Final clean verify: BUILD SUCCESS. The 18 Phase 1 tests passed on the maintained stack; 11 tests were added, including four boundary rules and five additional MySQL/API integration scenarios. Twelve tests in total exercised real MySQL. The final contract test also captured Logstash JSON output and confirmed its request ID, route, HTTP method, status and duration without logging the bearer token. The packaged application configuration count was zero.

The test JVM may report Mockito dynamic agent loading and initial Hibernate create-drop foreign-key cleanup warnings against empty disposable schemas. No deprecated/unchecked Java compiler diagnostic appeared in the final build output. These runtime warnings do not indicate a failed test or a legacy database migration. The temporary MySQL instance was stopped after verification.
