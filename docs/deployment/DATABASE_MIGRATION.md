# Database migration

Use the application configuration example with Hibernate validation and Flyway enabled. A fresh empty MySQL schema migrates through V1 through V4 automatically. Flyway baseline-on-migrate is disabled and clean is disabled in runtime configuration.

For an existing database, arrange a maintenance window and take a consistent backup with a verified restoration. Start by inspecting the schema and constraints using read-only information_schema queries. Compare the inventory and record counts with V1; the Phase 2 Hibernate schema is also supported. Review unexpected tables, foreign keys, orphan references, currency, monetary ranges, duplicate normalized identifiers and invalid quantities before proceeding. Resolve anomalies in the source data through an approved reconciliation process.

Restore the backup into a separate dedicated clone. With the application stopped and the clone connection verified, explicitly baseline the clone at version 1 using Flyway with the application's migration classes available, then migrate through V4. A controlled alternative is a one-time startup against the clone with `spring.flyway.baseline-on-migrate=true` and `spring.flyway.baseline-version=1`. Reset baseline-on-migrate to false after that startup. Validate migration history, IDs, record counts, financial aggregates, constraints and application startup. Test authentication, checkout and payment against the clone using disposable accounts. Existing plaintext authentication challenges are removed and corresponding legacy sessions are revoked. Users with superseded credentials need to authenticate or request a new challenge.

For old orders, line prices and quantities are retained and rounded to two decimals; product and coupon snapshots reflect the available records at migration time. Mixed currency orders or conflicting financial totals are rejected. Inspect the reconciliation results before approving a production migration.

MySQL DDL is nontransactional. If any migration fails, stop application startup and restore the verified backup or rebuild the disposable clone. Investigate the failure before retrying. Do not automatically repair Flyway history or rerun a partially applied migration.

Production migration requires the operator's approval and a successful rehearsal on a backup clone.

For a Phase 3 database already at version 2, Flyway applies V3 without baselining. The migration generates SKU and slug identifiers, creates opening inventory movements and adds the commerce workflow tables and columns. Test the backup clone and reconcile every product opening balance before approving the production upgrade.

A database already at V3 applies V4 additively. V4 creates notification outbox, inbox and audit tables, adds settlement/refund timestamps and reporting indexes. Legacy paid/refunded timestamps are reconstructed from the best available historical date and update timestamp. Validate the meaning of those reconstructed dates before historical reporting.
