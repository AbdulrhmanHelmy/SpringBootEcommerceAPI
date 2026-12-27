# Implementation status

Branch: codex/backend-v2. Original commit: 276d97b. Existing payment working-tree changes have been preserved. The verified Phase 1–2 foundation was published at commit 4634af8f. The source is updated through Phase 9. No deployment has been performed. Prior auth/payment work was carried forward through the domain refactor.

| Task | Priority | Status | Verification evidence and remaining limitations |
|---|---|---|---|
| P0-AUDIT | P0 | Delivered | Source and dependency inventory, baseline build and prioritized register; original live database remained outside audit scope |
| P1-SECURITY | P0 | Verified and published | 18 tests passed, seven real-MySQL integration tests; packaging and OSV verification complete. Existing schema migration, real SMTP/deployment validation and framework support lifecycle remain recorded prerequisites. |
| P2-API | P1 | Verified and published | Domain modules, typed versioned contracts, security/image validation, bounded pages, architecture rules and maintained Spring Boot 4.1.4. 29 tests passed (12 real-MySQL, four architecture); 153 OSV coordinates with zero matches, executable JAR excludes local config. Existing database migration remains pending. |
| P3-DATABASE | P0 | Verified and published | Flyway clean and fixture-legacy migration, decimal precision, constraints, indexes, audit/versioning and transaction locks verified. 37 tests passed including 20 real-MySQL tests; four equivalent container tests skipped because Docker is unavailable. Original database migration requires operator approval. |
| P4-DOMAINS | P0 | Verified and merged | Commerce workflows, concurrent checkout and cancellation, COD/demo payments, returns, inventory, catalog, image cleanup, customer profile and address operations. 41 tests passed, 24 used real MySQL, four Docker tests skipped; 171 OSV coordinates with zero matches. Provider sandbox and signed webhooks require external account configuration. |
| P5-ADVANCED | P2 | Verified and published | Durable notification outbox, inbox, scheduled jobs, retry/dead-letter processing, audit and reporting; infrastructure decision documented in ADR-006. 44 tests passed (27 real-MySQL), 4 corresponding Docker tests skipped; 171 OSV coordinates with zero matches. |
| P6-TESTING | P1 | Verified | 137 tests passed, 31 used real MySQL, four Docker tests skipped with equivalent local coverage. JaCoCo: 95.70% lines, 95.68% instructions, 85.54% branches and 94.40% methods. All 80% bundle gates passed. |
| P7-OPERATIONS | P1 | Verified and published | OPS-01 depends on DB-01 and TEST-01. JAR smoke, fresh restore, catalog load, CI lint and Compose configuration passed. [Hosted verification](https://github.com/AbdulrhmanHelmy/SpringBootEcommerceAPI/actions/runs/51592778377) passed tests, coverage, OSV, image build, Compose startup, backend journey and cleanup. |
| P8-INTEGRATION | P2 | Verified | FE-01 depends on P1–P7. Exported 66 versioned paths and repeated the seeded MySQL journey. See docs/api/INTEGRATION.md. Live provider calls excluded. |
| P9-RELEASE | P2 | Verified in CI | REL-01 depends on FE-01. JAR, MySQL restore, [Compose journey and API comparison](https://github.com/AbdulrhmanHelmy/SpringBootEcommerceAPI/actions/runs/51594700347) passed. Main packages the verified image as described in docs/project/RELEASE.md. |

Dependencies and acceptance criteria are in ROADMAP.md and issue-specific criteria and verification updates are in ISSUE_REGISTER.md. See docs/project/PHASE_6_REPORT.md, docs/testing/PHASE_6_TEST_REPORT.md and docs/project/PHASE_7_REPORT.md for verification results; Phase 1 reports retain historical evidence.

### OPS-01-E (P0, depends on OPS-01)

Container configuration and local port override reviewed against the operations guide. Java 21 accepts the JVM flags. Acceptance requires image secret inspection, disposable MySQL startup, public probes on 3000 and measured memory below 256 MiB under load. Open pending Docker and provider verification.
Offline Maven test passed with 107 successful tests and 37 skipped. Docker CLI unavailable.

### OPS-02 | P0 | Interrupted V2 on Enzonic

Depends on OPS-01, provider inventory and approved recovery target.
Accept after verified V1–V4, Hibernate validation and HTTP 200 UP on the
approved candidate. Local MySQL 8.4.13 with Java 21 passed application
startup (43.424 s), readiness and separate standalone migration with
Flyway validation. InterruptedMigrationTest passed (1060 and blocked retry).
External gate open pending original logs, backup review and clone verification.
See [migration procedure](../deployment/DATABASE_MIGRATION.md).
MAIL-01 (P1, depends on verified Brevo sender): fragment links, both templates and provider handling passed mocked tests and production builds. Live delivery and seven MySQL authentication tests pending.
