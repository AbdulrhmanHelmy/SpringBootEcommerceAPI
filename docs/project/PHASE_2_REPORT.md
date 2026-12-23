# Phase 2 completion report — Architecture and API quality

## Objective

Establish a domain-oriented monolith, validated typed API contracts, predictable error handling and pagination, a maintained dependency baseline, and executable regression/architecture verification.

## Implementation

- Reorganized the technical-layer packages into auth, user, catalog, cart, wishlist, order, payment, promotion, common and configuration. Retained legacy persistence entity and table names. Removed unused service interfaces and payment placeholders, old repository methods and obsolete comments.
- Added immutable records for requests, responses, paged collections, image delivery, order details and errors. All mapped API operations return selected DTO data or 204. Controllers depend on application services, not repositories or persistence entities. Mappings occur inside transactions and open-in-view is disabled.
- Added canonical /v1 routes for 47 controller operations while retaining their unversioned deprecated aliases. Authorization, token processing and rate limits apply equally to aliases. Creation returns 201 with Location; deletion and cancellation return 204. Generated OpenAPI describes the version and route security.
- Added Bean Validation constraints, safe field/parameter violations, typed conflict/provider errors, and request IDs with structured logging. Added paged collection results with count, totals, stable sort metadata and bounded input. Fixed the category/products endpoint to return actual paged products.
- Implemented image content/size/dimension validation, HTTPS provider delivery URLs, neutral provider errors and metadata-safe DTOs. Normalized known legacy HTTP Cloudinary URLs in response mapping.
- Confirmed admin all-order paging returns all orders, initialized missing wishlist state at its service boundary, rejected invalid request quantities and corrected the test payment response to reflect its actual recorded state. These are API-facing fixes; broader inventory, order, coupon and payment invariants remain scheduled for Phase 4.
- Upgraded the out-of-OSS-support 3.5 line to Spring Boot 4.1.4 with Spring Framework 7.0.12, Spring Security 7.1.4, Hibernate 7.4.18.Final and compatible Springdoc 3.2.1, Cloudinary HTTP5 2.6.0 and JJWT 0.13.0. Java 21 and MySQL are retained. Removed the older dependency overrides in favor of the supported BOM.

## Decisions and files

See [ADR-003](../decisions/ADR-003-domain-packages-and-api-versioning.md), [ADR-004](../decisions/ADR-004-supported-spring-release.md), the [module diagram](../architecture/MODULE_ARCHITECTURE.md), [API reference](../api/API_REFERENCE.md) and [error contract](../api/ERROR_CONTRACT.md).

Main-source packages were moved and renamed, with 95 Java source files in the resulting application. The POM, external configuration template and local ignored runtime configuration were updated. Existing Phase 1 tests were relocated and adapted to the maintained framework APIs; added ArchitectureTest, ApiContractIntegrationTest, ImageResponseTest and ApiExceptionHandlerTest. Audit, roadmap, test, decision, security and API documents were updated in English. The original Git history stays at 276d97b on codex/backend-v2; previous auth/payment changes were incorporated into the new modules. No commits, pushes or deployments were performed.

## Acceptance traceability

| Criterion | Evidence |
|---|---|
| API-01 safe HTTP errors | MVC validation/status regression cases, unit server-error test, correlated request logging and no sensitive data |
| API-02 immutable DTOs and boundary | Real-MySQL product, cart, order, payment, profile payload checks; architecture rules |
| API-03 validation and pages | Bad body/query and positive ID tests; page metadata, stable order, count, limit and sort checks |
| API-04 category query and OpenAPI | Category products page and generated versioned response/security contract tests |
| API-05 domain conventions | Package restructuring and four executable architecture tests |
| SEC-11 image handling | Content/size/dimensions, authorization, secure delivery and mock provider behavior checks |
| DEP-02 dependency/dead code cleanup | Build, removed dead placeholders and dependency changes; actual source compiler output reviewed |
| DEP-03 maintained release | ADR-004, Boot 4 regression and resolved dependency OSV inventory |

## Remaining limitations

Legacy database compatibility and Flyway migration are not verified against the existing configured database. The current local configuration uses validate; the tests generated only a dedicated disposable schema. Monetary persistence remains floating-point until Phase 3, and core checkout idempotency, inventory concurrency, repeated cancellation, coupon accounting, order/payment state and provider compensation remain Phase 4. Actual SMTP and Cloudinary integrations are mocked in the tests. No coverage, load or query-count measurements have been obtained. The development branch is not deployed.

Next phase: P3-DATABASE, after owner approval. Establish migrations, preserve legacy records, convert monetary fields safely and implement constraints, index strategy and transaction/concurrency foundations.


## Final verification and security review

- Maven wrapper clean verify completed successfully with 29 tests (zero failures, errors or skips); 12 tests ran against MySQL 8.4.13, four enforced architectural boundaries, and all 18 Phase 1 tests passed on the new stack. Eleven tests were added in this phase.
- Final executable JAR inspection returned zero packaged application configuration files; the external configuration remains ignored by Git.
- The latest resolved Maven inventory included 153 coordinates and OSV returned zero component/advisory pairs, compared with 84 matched pairs in Phase 0 and three in Phase 1. The scan is limited to the queried version inventory.
- The release verification also confirmed correlated structured JSON logs, canonical/legacy authorization, OpenAPI error component references and page count/sort metadata. The disposable MySQL server was stopped. See [Phase 2 test report](../testing/PHASE_2_TEST_REPORT.md) and [dependency review](../security/PHASE_2_DEPENDENCY_REVIEW.md).

The Phase 2 criteria are verified within this isolated environment. Owner approval is required before Phase 3.
