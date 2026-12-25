# Database migration

Use the application configuration example with Hibernate validation and Flyway enabled. A fresh empty MySQL schema migrates through V1 through V4 automatically. Flyway baseline-on-migrate is disabled and clean is disabled in runtime configuration.

For an existing database, arrange a maintenance window and take a consistent backup with a verified restoration. Start by inspecting the schema and constraints using read-only information_schema queries. Compare the inventory and record counts with V1; the Phase 2 Hibernate schema is also supported. Review unexpected tables, foreign keys, orphan references, currency, monetary ranges, duplicate normalized identifiers and invalid quantities before proceeding. Resolve anomalies in the source data through an approved reconciliation process.

Restore the backup into a separate dedicated clone. With the application stopped and the clone connection verified, explicitly baseline the clone at version 1 using Flyway with the application's migration classes available, then migrate through V4. A controlled alternative is a one-time startup against the clone with `spring.flyway.baseline-on-migrate=true` and `spring.flyway.baseline-version=1`. Reset baseline-on-migrate to false after that startup. Validate migration history, IDs, record counts, financial aggregates, constraints and application startup. Test authentication, checkout and payment against the clone using disposable accounts. Existing plaintext authentication challenges are removed and corresponding legacy sessions are revoked. Users with superseded credentials need to authenticate or request a new challenge.

For old orders, line prices and quantities are retained and rounded to two decimals; product and coupon snapshots reflect the available records at migration time. Mixed currency orders or conflicting financial totals are rejected. Inspect the reconciliation results before approving a production migration.

MySQL DDL is nontransactional. If any migration fails, stop application startup and restore the verified backup or rebuild the disposable clone. Investigate the failure before retrying. Do not automatically repair Flyway history or rerun a partially applied migration.

Production migration requires the operator's approval and a successful rehearsal on a backup clone.

For a Phase 3 database already at version 2, Flyway applies V3 without baselining. The migration generates SKU and slug identifiers, creates opening inventory movements and adds the commerce workflow tables and columns. Test the backup clone and reconcile every product opening balance before approving the production upgrade.

A database already at V3 applies V4 additively. V4 creates notification outbox, inbox and audit tables, adds settlement/refund timestamps and reporting indexes. Legacy paid/refunded timestamps are reconstructed from the best available historical date and update timestamp. Validate the meaning of those reconstructed dates before historical reporting.

## OPS-02 — Interrupted V2 and offline initialization

Stop all writers and restart loops. Use a read-only account with provider CA and
JDBC sslMode=VERIFY_IDENTITY. Supply ECOMMERCE_DB_URL (without credentials),
ECOMMERCE_DB_USERNAME and ECOMMERCE_DB_PASSWORD in process environment only.
Keep credentials out of logs and command arguments. Collect the first failure
log and run these read-only checks before considering any change.

```sql
SELECT DATABASE(), VERSION();
SELECT installed_rank, version, description, success, execution_time
FROM flyway_schema_history ORDER BY installed_rank;
SHOW CREATE TABLE order_item;
SELECT table_name, column_name, column_type, is_nullable
FROM information_schema.columns WHERE table_schema=DATABASE()
ORDER BY table_name, ordinal_position;
SELECT table_name, constraint_name, constraint_type
FROM information_schema.table_constraints WHERE table_schema=DATABASE();
```

V1 lacks both snapshots. V2 removes foreign keys, changes authentication
data, converts enums and rounds money before executing this statement:

```sql
ALTER TABLE order_item ADD product_name VARCHAR(255), ADD product_currency VARCHAR(3);
```

MySQL 1060 on product_name means the column already exists at execution.
Committed DDL survives interruption. A failed history row normally blocks
retry before that statement. The original interruption requires separate
evidence. Skipping duplicate columns risks overwriting historical snapshots
and leaves other partial changes unresolved. Repair alone cannot undo DDL.
Keep history intact. Preserve a verified backup of the failed state.
For valuable data, restore a verified pre-failure backup into a new isolated
schema and rehearse the matching upgrade above. Without that backup, stop
for a reviewed reconciliation on a clone. For a confirmed unused database,
request a separate empty schema and explicit cutover approval.

### Local Flyway process for a new schema only

Use Java 21 and the exact reviewed release jar. Confirm host, exclusive access,
empty schema and full metadata visibility with the operator. Obtain approval
before any external writes. Set EXPECTED_SCHEMA to the approved schema name
and EMPTY_SCHEMA_APPROVAL to MIGRATE_EMPTY in a dedicated shell. Use the
three environment variables above with a scoped migration account. From
the repository root in PowerShell:

```powershell
$release = (Resolve-Path target/ecommerce-api-0.0.1-SNAPSHOT.jar).Path
$runner = (Resolve-Path scripts/MigrateEmpty.java).Path
$work = New-Item -ItemType Directory -Path (Join-Path $env:TEMP ([guid]::NewGuid()))
Push-Location $work.FullName
try {
    jar xf $release BOOT-INF/lib BOOT-INF/classes
    if ($LASTEXITCODE) { throw 'Extraction failed' }
    java -cp 'BOOT-INF/classes;BOOT-INF/lib/*' $runner
    if ($LASTEXITCODE) { throw 'Stop and inspect history' }
} finally {
    Pop-Location
    Remove-Item Env:EMPTY_SCHEMA_APPROVAL
}
```

Check four successful rows. Start the same jar locally with the application
environment from config/application.example.properties and isolated test
integrations. Use a disposable clone for startup verification.

```powershell
java -jar $release --spring.config.location=config/application.example.properties --server.address=127.0.0.1 --ecommerce.jobs.enabled=false --ecommerce.seed.enabled=false
```

Require Hibernate validate, successful startup and anonymous HTTP 200 UP
from GET /api/actuator/health/readiness on the configured port before release.
For InterruptedMigrationTest supply EMPTY_INTERRUPTION_TEST_URL pointing to
a new empty loopback schema named interrupted and ECOMMERCE_TEST_MYSQL_USERNAME
and ECOMMERCE_TEST_MYSQL_PASSWORD. The test deliberately leaves failed V2.
