# Prioritized issue register

All issues are open unless explicitly stated. Evidence is static working-tree inspection except build/test observations in CURRENT_STATE.md. Priorities: P0 immediate security/integrity, P1 required correctness, P2 maintainability or capability, P3 conditional improvement. Classes: D confirmed source defect, R security or integrity risk needing runtime verification, F incomplete feature, T technical debt, O optional improvement. Dependencies reference issue IDs or phase gates. Each acceptance criterion is a future verification requirement; execution has not occurred.

| ID | Priority / class | Evidence and description | Phase / dependencies | Acceptance evidence required |
|---|---|---|---|---|
| SEC-01 | P0 D | JWTUtil committed symmetric key; history from 24d29d7 | 1 | External key, old signed tokens rejected, no secret in tracked source/config |
| SEC-02 | P0 D | User.getPassword/toString, UserController, Payment.user expose credentials | 1 / SEC-01 | MockMvc response and nested payment never contain hash or security internals |
| SEC-03 | P0 D | ControllerAspect logs UserDTO and JWT results; EmailVerificationService logs token | 1 | Capture logs for login/register/verify/payment and assert no secret values |
| SEC-04 | P0 D | JWTFilter uncaught parsing exceptions and incomplete chain forwarding | 1 / SEC-01 | Invalid, expired, malformed, missing and already-authenticated requests return consistent outcomes |
| SEC-05 | P0 R | JWT validation ignores account active/verified and persisted Session | 1 / SEC-01 | Disabled users and revoked sessions rejected, role/resource boundaries tested |
| SEC-06 | P1 F | 24-hour JWT; Session raw token; no refresh/logout/revocation | 1 / SEC-01, SEC-05 | Short access TTL, hashed refresh credential, atomic rotation/reuse rejection/logout |
| SEC-07 | P1 D | Random five-digit verification, logs, localhost link, non-atomic redemption | 1 / SEC-03 | Cryptographically secure expiring single-use tokens, configured URL, concurrent redemption tested |
| SEC-08 | P1 R | verifyToken changes detached user without explicit save/transaction | 1 / SEC-07 | Reload verified user in a new transaction; expired/reused tokens rejected |
| SEC-09 | P1 F | Register/login lack constraints, recovery/reset/rate limits; email operation outside atomic registration | 1 / SEC-07 | Invalid/duplicate registration, neutral auth errors, reset and abuse limits verified |
| SEC-10 | P1 R | CorsConfig wildcard, FilterChain duplicate/prefix mismatches, cleanup unmatched, no explicit session policy | 1 / SEC-05 | Public/admin/user matrix including preflight, cleanup, actuator, security headers and session behavior |
| SEC-11 | P1 R | ImageService unrestricted upload, insecure URL field, provider metadata exposure | 2 / SEC-02 | Content/size checks, secure URLs, safe DTO and authorization tests |
| DEP-01 | P1 R | Spring Security 6.5.3 falls in affected CVE-2025-41248 range; OSV version matches recorded in DEPENDENCY_AUDIT.md | 1 | Resolved dependency SBOM and advisory scan, patched compatible versions or documented applicability |
| DEP-02 | P2 T | POM TestNG RELEASE compile dependency; deprecated/unchecked compilation | 2 / DEP-01 | Remove unused dependency, deterministic resolution, address warnings and pass build |
| API-01 | P1 D | ControllerAspect catches Throwable and returns 500/raw exception messages | 2 / SEC-03 | Structured 400/401/403/404/409/500 tests, no sensitive details |
| API-02 | P1 T | API_Response Object and entity serialization; controllers query repos | 2 / SEC-02 | Typed validated DTO contracts, module boundaries and serialization regression tests |
| API-03 | P1 D | No Bean Validation on DTOs/controllers; no pagination metadata | 2 | Invalid bodies/params rejected, bounded pages include total/count/sort metadata |
| API-04 | P2 D | Category products endpoint fetches association hidden by JsonIgnore; overlapping OpenAPI roles | 2 / API-02 | Correct response and authorization documented and contract tested |
| API-05 | P2 T | Layer packages, inconsistent casing/naming, dead comments and interfaces | 2 / API-02 | Domain boundaries, conventions, clean build, targeted architecture tests |
| DB-01 | P0 R | Unversioned Hibernate update, ignored config; live schema unknown | 3 | Flyway clean install and validated legacy migration plan preserving data |
| DB-02 | P0 D | Double monetary values in seven fields/models and DTOs | 3 / DB-01 | Decimal migration, explicit rounding/currency, exact arithmetic and reconciliation tests |
| DB-03 | P1 R | No uniqueness for email/coupon/token; nullable fields; cart item duplicates; wishlist cardinality | 3 / DB-01 | MySQL constraint and concurrent duplicate tests; many-to-many membership verified |
| DB-04 | P1 R | Ordinal role/order/coupon enums; broad delete cascades; mutable historical references | 3 / DB-01 | Preserve enum meaning and historical order/payment records through migration/deletion tests |
| DB-05 | P1 R | No locking/versioning; eager/default to-one graph; no explicit indexes | 3 / DB-01 | Lock strategy proven, query counts and explain plans measured, indexes tested |
| DB-06 | P2 T | Payment repository Date vs LocalDateTime, incomplete audit timestamps | 3 / DB-01 | Correct query types and timestamp lifecycle integration tests |
| CART-01 | P0 D | Cart.addItem accepts negative/zero, compares only incoming quantity | 4 / DB-03 | Positive quantities, cumulative stock limit and duplicate-line tests |
| CART-02 | P1 R | getOrCreateCart and mutations can race; updateQuantity removes negatives | 4 / DB-03, DB-05 | Concurrent single-cart creation, serialized updates, explicit quantity semantics |
| CART-03 | P1 D | FavListService mutations assume prior GET; relation prevents shared products potentially | 4 / DB-03 | First mutation works, shared products across users, duplicate/removal semantics |
| INV-01 | P0 R | Checkout reads then writes stock; no atomic predicate, lock or version | 4 / DB-05, CART-01 | Parallel checkout with final unit results in exactly one success; rollback verified |
| INV-02 | P1 F | Product stock direct writes, no reservation/history/reconciliation | 4 / INV-01 | Auditable movements, low-stock/reconciliation and justified reservation strategy |
| ORD-01 | P0 D | cancelOrder restores stock and decrements coupon even when already canceled | 4 / INV-01, COUPON-01 | Sequential and parallel cancellation restore exactly once |
| ORD-02 | P0 D | Checkout allows empty cart and invalid product/quantity/currency; no idempotency | 4 / CART-01, DB-02, INV-01 | Empty/unavailable/mixed currency rejected; duplicate key returns same order without double stock |
| ORD-03 | P0 D | Update permits canceled/paid orders and changes total without payment update | 4 / DB-02, PAY-01 | State and monetary invariant tests across updates and payment |
| ORD-04 | P1 D | getAllOrders filters by current admin; customer history no endpoint | 4 / API-03 | Admin sees all permitted orders; customer sees only own history with page metadata |
| ORD-05 | P1 D | deleteOrder erases history and bypasses reconciliation; only partial state rules | 4 / DB-04, ORD-01 | Explicit transition matrix; historical snapshots/shipping/tracking; no destructive financial deletion |
| COUPON-01 | P0 D | use compounds discounts, replacement ignores prior usage, cancel decrements below zero | 4 / DB-02, DB-03 | Reapply/replace/cancel, expiry/minimum and bounded monetary discount tests |
| COUPON-02 | P0 R | Plain read/increment counter vulnerable to concurrent usage | 4 / DB-05, COUPON-01 | Last usage slot redeemed once in parallel; transactional rollback |
| COUPON-03 | P2 F | No customer validation or safe coupon versioning | 4 / COUPON-01 | Customer eligibility endpoint and historical discount preserved |
| PAY-01 | P0 D | PaymentController success while service only saves method; stubs return null/empty | 4 / DB-02 | Demonstration status labeled and transitions enforced; payment amount matches order |
| PAY-02 | P1 F | TestPay.refund null; paid cancellation credits balance without real refund | 4 / PAY-01, ORD-01 | Idempotent sandbox/demo refund, rollback, COD flow, webhook validation and reconciliation where applicable |
| CAT-01 | P1 F | Catalog lacks SKU/slug/search/sort/availability rules and variants | 4 / DB-03, API-03 | Unique identifiers, bounded search/filter/sort and availability tests |
| CAT-02 | P1 R | Category delete cascades products; Cloudinary upload/delete not transactionally coupled | 4 / DB-04, SEC-11 | Historical references preserved, provider failure/retry and compensation tested |
| USER-01 | P2 F | No profile, address, customer admin/account workflows | 4 / SEC-09 | Owner/admin operations and cross-user rejection tests |
| ADV-01 | P2 F | No durable notification delivery, analytics, audit trail | 5 / phase 4 | Reliable processing/retries and reporting verified with documented trade-offs |
| ADV-02 | P3 O | No cache/broker; need not justified by current evidence | 5 / ADV-01 | Measurements and ADR before introduction; invalidation/delivery tests if chosen |
| TEST-01 | P1 T | Only contextLoads, no DB integration or coverage measurement | 1–6 / infrastructure availability | Domain, API, security, concurrency, rollback, constraint and contract suites; 80% meaningful critical logic coverage measured |
| OPS-01 | P1 T | No Docker/CI/config template/health policy or backup plan | 7 / DB-01, TEST-01 | Fresh reproducible environment, test/security gates, health/readiness, backup recovery and load measurements |
| FE-01 | P2 F | No finalized versioned contracts, seed/journey validation for frontend | 8 / phases 1–7 | Exported OpenAPI, documented auth/errors, deterministic seed, customer/admin journeys |
| REL-01 | P2 F | No release review, case study, measured results | 9 / phase 8 | Final scans/tests/deploy verified, diagrams/release notes/demo/CV content with real measurements only |

Static risk entries remain subject to runtime confirmation. Dependency applicability and remediation, historical entropy scans, MySQL schema/constraint validation, security matcher behavior and query measurements are outstanding; no issue has been fixed in phase 0.


## Phase 1 findings and remediation update

Phase 0 observations above remain historical source evidence. The following statuses apply to the current development branch. Verification covers the disposable MySQL environment; the existing application database remains untouched. See docs/security/PHASE_1_REPORT.md and docs/testing/TEST_REPORT.md.

| ID | Status | Phase 1 evidence / remaining limitation |
|---|---|---|
| SEC-01 | Verified locally | External random key, key-change rejection test and packaged configuration exclusion; deployed keys must be rotated separately. |
| SEC-02 | Verified | User profile DTO, User password excluded, Payment.user excluded; serialization and /user tests. |
| SEC-03 | Verified | Removed argument/response aspect; mail debug disabled; output capture during actual auth lifecycle confirms fixture credentials and tokens absent. |
| SEC-04 | Verified | JWT parser, filter forwarding, malformed/expired signature and database-unavailable tests. |
| SEC-05 | Verified | Session lookup and enabled/verified checks; cross-user order/payment and disabled-account tests. |
| SEC-06 | Verified | Actual MySQL login/rotation/replay/logout/expiration and concurrent refresh tests. |
| SEC-07 | Verified | Hashed verification challenge, purpose and expiry tests, concurrent consumption; resend implemented and available, with separate live delivery verification pending. |
| SEC-08 | Verified | Verification reload in separate transaction and duplicate redemption rejected. |
| SEC-09 | Verified locally | Registration/login validation, concurrent registration, reset and rate-limit tests. Delivery mocked; multi-node abuse controls and production SMTP remain later operational work. |
| SEC-10 | Verified locally | Explicit role rules, denied unmatched routes, CORS allowed/disallowed, stateless setup, secured admin and headers/OpenAPI checks. Tests cover representative routes; comprehensive route matrix remains Phase 6. |
| DEP-01 | Reviewed and remediated | Spring Security 6.5.11, final OSV scan 130 coordinates and three residual component matches with static applicability review. See DEP-03. |
| DEP-02 | Partial | Removed unused TestNG RELEASE dependency; other layer/compiler cleanup remains Phase 2. |

| ID | Priority / class | Description / evidence | Phase / dependencies | Acceptance / status |
|---|---|---|---|---|
| SEC-12 | P0 D | Local ignored application properties were copied by Maven as application resources, placing sensitive configuration in build output | 1 | Local file moved outside resources; Maven exclusions; final JAR has zero packaged application configuration files. Verified. |
| DEP-03 | P1 R | Spring Boot 3.5.16 is end of public OSS support; residual vendor CVEs require features absent here | 2 / DEP-01 | Evaluate supported Boot 4.x and dependencies, document ADR, run compatibility/security suites and repeat scan. Open. |
| SEC-13 | P1 R | Existing database can contain legacy raw credentials and duplicate emails; new security mappings require additive schema changes | 3 / DB-01, SEC-01 | Read-only legacy inventory, backup, duplicate reconciliation, verified migration and approved disposal of obsolete credential columns/values; old tokens must remain unusable. Open. |

## Phase 2 verification update

| ID | Status | Evidence / remaining scope |
|---|---|---|
| API-01 | Verified | Typed error envelope, 400/401/403/404/405/409/413/415/429/500/502/503 handling, request correlation and safe HTTP logs. Representative HTTP tests and neutral 500 unit test. |
| API-02 | Verified | All controllers use typed DTO response records, service-level mapping, no repository/entity dependencies (ArchitectureTest), OSIV disabled, MySQL contract tests. |
| API-03 | Verified | Validated bodies and parameters, positive IDs, bounded zero-based pages, count/total/sort metadata and stable ID ordering tested. |
| API-04 | Verified | Category products return an actual paged product list; generated OpenAPI v1, deprecated aliases, roles, success/error schemas and security metadata verified. |
| API-05 | Verified | Eight domain packages plus common/configuration; obsolete interfaces, strategy stubs, dead repository queries and comments removed; four architecture rules passed. |
| SEC-11 | Verified locally | JPEG/PNG content, size/dimensions, unauthorized upload, HTTPS provider result, legacy URL mapping and metadata-safe DTO tested with mocked provider; live provider and compensation remain Phase 4/7. |
| DEP-02 | Verified for Phase 2 | Removed unused dependency and methods, switched maintained SDK, BOM-managed versions and clean compile; test-only framework/DDL warnings are documented separately. |
| DEP-03 | Verified | ADR-004 selected maintained Boot 4.1.4; full regression suite on MySQL; OSV version scan 153 resolved coordinates, zero version matches. |
| ORD-04 | Partial | Admin all-orders query fixed and paginated; customer order history is still Phase 4. |
| CART-01 | Partial | HTTP request quantities are validated; domain cumulative-stock rules remain Phase 4. |
| CART-03 | Partial | Wishlist mutations can initialize missing list and return conflict on duplicate; database membership relationships remain Phase 3. |
| PAY-01 | Partial | Test-method endpoint returns actual PENDING state and accurate message; payment processing and transitions remain Phase 4. |

The existing database is untouched. Core domain invariants, provider compensation and unfinished workflows retain their existing priority.

## Phase 3 verification update

| ID | Status | Evidence and remaining limitations |
|---|---|---|
| DB-01 | Verified on disposable MySQL | Clean installation, repeat migration, explicit legacy baseline, preserved fixture IDs and denied invalid legacy data before schema mutation. Original database requires approved backup and rehearsal. |
| DB-02 | Verified | DECIMAL(19,2), BigDecimal DTOs, HALF_UP rounding and currency snapshots; legacy amounts and exact 0.27 checkout tested. |
| DB-03 | Verified | Unique identifiers, restrictive foreign keys, positive quantity and stock/coupon checks; shared wishlist membership and duplicate rejection tested. |
| DB-04 | Verified | Legacy ordinal conversion and order-line snapshot retention tested; reference-safe deletion and repeated cancellation implemented. Full state policy is Phase 4. |
| DB-05 | Verified locally | Deterministic database locking, optimistic versions, concurrent stock and coupon checkout, bounded catalog query count and category index EXPLAIN tested. Production workload measurement remains Phase 7. |
| DB-06 | Verified locally | Obsolete Date query removed, UTC entity creation/update callbacks and aggregate version lifecycle tested. Bulk session revocation records its separate lifecycle timestamp. |
| SEC-13 | Verified on legacy fixtures | Raw token columns removed, old session revoked, Phase 2 hashed credentials retained. Live data inventory, backup and operator approval remain required. |
| CART-01–03, INV, ORD, COUPON, PAY, CAT | Partial | Infrastructure and transaction invariants implemented, with representative concurrency tests. Complete workflow acceptance remains Phase 4. |

## Phase 4 verification update

| ID | Status | Evidence and scope |
|---|---|---|
| CART-01–03 | Verified locally | Cumulative limits, availability, server totals, serialized customer mutations and shared wishlist membership. |
| INV-01–02 | Verified locally | Row locking, stock movements, restoration, reconciliation and low-stock endpoint; reservation occurs only at checkout. |
| ORD-01–05 | Verified locally | Idempotent checkout key, state matrix, refund/cancellation, customer history, historical snapshots, shipment/tracking and administered returns. |
| COUPON-01–03 | Verified locally | Quote, exact totals, reuse/replacement/removal, limited concurrent redemption and historical terms. |
| PAY-01–02 | Verified for configured methods | TEST and COD state transitions, idempotent local confirmation/refund and reconciliation. External provider sandbox and webhook verification require provider setup. |
| CAT-01–02 | Verified locally | SKU and slug, catalog search/filter/sort, paginated reads, protected history and image cleanup retry and compensation. Independent SKUs represent separately stocked products. |
| USER-01 | Verified locally | Profile, owner-scoped addresses, customer history and administrator management with session revocation. |

## Phase 5 verification update

| ID | Status | Verification and limitations |
|---|---|---|
| ADV-01 | Verified locally | V4 transactional outbox, customer inbox, leased worker, retry/dead-letter recovery, periodic cleanup, transaction-bound audit entries and bounded administrator reports. Real MySQL tests exercise rollback, concurrency, recovery, ownership and reporting. |
| ADV-02 | Evaluated; infrastructure deferred | ADR-006 documents the measured catalog query bound, cache invalidation strategy if later needed, and database outbox rationale. Redis and RabbitMQ require evidence of performance or delivery needs beyond the current architecture. |

## Phase 6 verification update

| ID | Status | Evidence and remaining limitations |
|---|---|---|
| TEST-01 | Verified | 141 discovered tests: 137 passed, 0 failures, 0 errors, 4 Docker-only cases skipped; equivalent MySQL cases passed locally. JaCoCo across all 144 application classes: 95.70% lines, 95.68% instructions, 85.54% branches, 94.40% methods. Coverage profile checks 80% line, instruction and branch coverage. The complete suite, database constraints, concurrent operations, failure recovery and four regression fixes are documented in PHASE_6_TEST_REPORT.md. |

## Operations verification

| Task | Priority | Dependencies | Acceptance and evidence | Limitations |
|---|---|---|---|---|
| OPS-01 | P1 | DB-01, TEST-01 | Reproducible environment, CI, health, metrics, scans, load testing and backup recovery. Maven verification, JAR journey, load and fresh restore passed. See PHASE_7_REPORT.md. | Verified on [GitHub Actions](https://github.com/AbdulrhmanHelmy/SpringBootEcommerceAPI/actions/runs/51592778377) after replacing JJWT. Local Docker unavailable. Load figures cover loopback only. |

### Phase 8 verification

| ID | Priority | Dependencies | Acceptance and evidence | Limitations |
|---|---|---|---|---|
| FE-01 | P2 | P1–P7 | Verified 66 canonical paths plus 66 aliases from the running JAR. Seed repeatability, login, refresh, admin processing, customer history, refund and inventory reconciliation passed on MySQL. See docs/api/INTEGRATION.md. | Cloudinary and SMTP use fixtures. |

### Phase 9 verification

| ID | Priority | Dependencies | Acceptance and evidence | Limitations |
|---|---|---|---|---|
| REL-01 | P2 | FE-01 | Release notes, diagrams, demo, case study and measured results in docs/project/RELEASE.md. [Verified candidate f69ac15](https://github.com/AbdulrhmanHelmy/SpringBootEcommerceAPI/actions/runs/51594700347) passed Maven, OSV, non-root image inspection, Compose startup, smoke and route comparison. Each main push gates its image archive on the same checks. | Disposable deployment only. External providers excluded. |

### OPS-01-E | P0 | EthioDeploy startup

Depends on OPS-01 and external MySQL. Accept after image inspection, clean migrations, anonymous probes on 3000 and measured peak below 256 MiB under load. Static configuration reviewed. Docker verification pending.

### OPS-02 | P0 | Interrupted V2 on Enzonic

Depends on OPS-01, provider inventory and approved recovery target.
Accept after verified V1–V4, Hibernate validation and HTTP 200 UP on the
approved candidate. Local MySQL 8.4.13 with Java 21 passed application
startup (43.424 s), readiness and separate standalone migration with
Flyway validation. InterruptedMigrationTest passed (1060 and blocked retry).
External gate open pending original logs, backup review and clone verification.
See [migration procedure](../deployment/DATABASE_MIGRATION.md).
MAIL-01 | P1 | Open | Requires Brevo tracking controls and authorized inbox. Verify both links arrive intact without tracking and expire after 15 minutes. Mocked API and link tests passed. Live delivery pending.
