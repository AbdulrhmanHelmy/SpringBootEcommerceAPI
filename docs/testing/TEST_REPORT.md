# Phase 1 test report

## Executed baseline

Date: 2026-12-22. Java 21.0.13.1, Maven wrapper 3.9.11, Spring Boot 3.5.16, MySQL Community Server 8.4.13 (Windows portable distribution). A dedicated loopback instance and test-only database/account were provisioned temporarily under the operating system temporary directory. No existing database was used.

| Suite | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| ECommerceApiApplicationTests | 1 | 0 | 0 | 0 |
| AccountRateLimiterTest | 2 | 0 | 0 | 0 |
| AuthenticationIntegrationTest | 7 | 0 | 0 | 0 |
| JWTFilterTest | 2 | 0 | 0 | 0 |
| JWTUtilTest | 4 | 0 | 0 | 0 |
| SerializationTest | 2 | 0 | 0 | 0 |
| Total | 18 | 0 | 0 | 0 |

Final Maven verify: BUILD SUCCESS. A preceding clean verify also succeeded. The executable JAR inspection returned zero packaged application configuration files.

## Tested behavior

- Access JWT claims, lifetime, invalid signature, key rotation, missing audience, expiry and weak key configuration.
- Filter chain forwarding with an existing authentication and rejection when session persistence is unavailable.
- Account rate limiting, password byte-length boundary and API-level 429 response.
- Serialization and diagnostic redaction for user/password, authentication requests, token pairs and nested payment user references.
- Real MySQL registration, BCrypt storage, verification, login, token hash persistence, rotation, replay rejection, logout, password reset and all-session revocation; captured application output excludes test credentials and tokens.
- Real MySQL concurrent refresh, concurrent registration uniqueness/neutral acknowledgement, verification expiry and concurrent one-time challenge consumption.
- Expired session authentication/refresh rejection and session cleanup.
- Authenticated profile contract, missing/malformed credentials, owner/admin order access, cross-account order and payment rejection, admin cleanup policy, disabled account, allowed/disallowed CORS, HTTPS security headers, and generated OpenAPI security metadata.

The context test uses the test properties file and does not use a live datasource. The integration suite uses real MySQL with the application ORM schema generated in the dedicated disposable database; external SMTP is mocked and Cloudinary is not called. No live provider integration, legacy schema migration, code coverage, load or performance measurements have been obtained. The existing ImageService unchecked compiler warning and legacy library logging discovery warning remain for Phase 2. Hibernate may log initial foreign-key drop warnings during create-drop against an empty schema; the subsequent schema creation and repository tests passed.

## Reproduction

The suite loads only classpath:/application-test.properties, so workspace runtime credentials are excluded. To run MySQL integration tests, provision a disposable loopback MySQL database named ecommerce_phase1_test and grant a dedicated test account privileges only in that database. The test suite intentionally uses create-drop. Never point it at a database with valuable data.

```powershell
$env:ECOMMERCE_TEST_MYSQL_URL = 'jdbc:mysql://127.0.0.1:33367/ecommerce_phase1_test'
$env:ECOMMERCE_TEST_MYSQL_USERNAME = '<dedicated test user>'
$env:ECOMMERCE_TEST_MYSQL_PASSWORD = '<dedicated test password>'
./mvnw.cmd -B clean verify
```

When the exact loopback test database URL variable is absent, the integration class is skipped by JUnit. The default Maven build still runs the context/unit tests. Testcontainers, CI database provisioning and measured critical business coverage are part of the database/testing phases.

Surefire results are generated under target/surefire-reports and are not committed.


The temporary MySQL server was stopped after verification. Its portable distribution and isolated test setup remain outside the repository for subsequent local tests.
