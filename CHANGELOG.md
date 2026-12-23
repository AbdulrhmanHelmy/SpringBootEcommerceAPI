# Changelog

## Unreleased — 2.0 development

### Phase 6 — Comprehensive testing

- Added JaCoCo reports for the complete application and an 80% line/instruction/branch coverage verification profile.
- Expanded domain and service tests, state transition matrix, security boundaries, concurrency, rollback and concrete MySQL constraint verification.
- Corrected checkout CORS header policy, negative money rounding, invalid image result compensation and COD fulfillment eligibility based on regression tests.

### Phase 5 — Reliable background processing and reporting

- Added transactional order and payment notification outbox, durable customer inbox, leased worker, retry backoff, dead-letter recovery and owner-scoped read state.
- Added periodic authentication and image cleanup jobs and configurable scheduling.
- Added transactional audit entries for account, catalog, order, coupon and payment workflows, and administrator audit queries.
- Added currency- and method-separated settlement/refund analytics, order counts and historical product sales ranking.
- Added V4 migrations, recovery and authorization integration scenarios, and an infrastructure decision for Redis and RabbitMQ.

### Phase 4 — Core commerce workflows

- Added unique SKU and slug identifiers, catalog search/filter/sort, and stock movement tracking and reconciliation.
- Added server-calculated cart totals, replay-safe checkout, customer order history, shipping and tracking, administrator fulfillment and returns.
- Added coupon eligibility quotes and removal, explicit demonstration and cash-on-delivery confirmation, refund and reconciliation rules.
- Added customer profile and shipping address operations, administrator customer controls and queued image cleanup with retry and rollback compensation.
- Added Flyway V3 and real-MySQL workflow regression scenarios.

### Phase 3 — Database integrity

- Added Flyway migrations, legacy credential removal, schema validation, uniqueness, check constraints and indexes.
- Migrated monetary values to decimal precision, introduced immutable order snapshots, and recorded entity audit timestamps and aggregate versions.
- Serialized checkout, stock and coupon mutations through database row locks and protected referenced history against deletion.
- Added real-MySQL migration, constraint and concurrency tests with a Testcontainers option.

### Phase 2 — Architecture and API quality

- Reorganized the monolith into domain-oriented packages and added executable architecture boundary rules.
- Introduced typed immutable request/response records, validated inputs, stable bounded pages, centralized errors and request correlation.
- Added canonical /v1 API routes and deprecated aliases with equivalent authorization.
- Fixed category product paging and admin all-order listing; isolated image provider access and validated image content, size and secure delivery URLs.
- Removed unused interfaces, payment strategy placeholders, dead repository queries and argument logging remnants; disabled open-in-view.
- Upgraded to maintained Spring Boot 4.1.4 with compatible framework, JSON, JWT, OpenAPI and Cloudinary dependencies.
- Added real-MySQL contract, image and architecture regression tests.

### Phase 1 — Security and authentication

- External signing configuration and short-lived access credentials tied to database sessions.
- Rotating hashed refresh credentials, reuse detection, logout and account-wide revocation on password reset.
- Validated registration and login, purpose-specific email verification and password recovery, and bounded authentication rate limits.
- Explicit stateless authorization, origin policies and security headers, protected cleanup operations and neutral API errors.
- Removed credential logging and exposed user security data; protected local configuration from packaging.
- Updated Spring Boot and selected dependency versions after advisory review.
- Added unit and actual MySQL authentication/security regression coverage.

The login payload, verify endpoint method and admin cleanup routes have changed; see docs/api/AUTHENTICATION.md. Phase 0 documented the original implementation and prioritized repairs.
