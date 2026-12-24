# Backend operations and recovery

## Disposable development stack

Use Docker Engine with Compose, or Java 21, the Maven wrapper and a dedicated MySQL 8.4 schema. Compose uses a private database network, a persistent named volume and a loopback-only API port. Copy .env.example to .env and fill all required settings. Generate independent random database credentials and a base64 signing key from at least 32 random bytes. For the local exercise set ECOMMERCE_SEED_ENABLED=true and provide distinct demo passwords of 12–72 UTF-8 bytes. Existing matching demo emails and SKUs are preserved.

```powershell
Copy-Item .env.example .env
docker compose config --quiet
docker compose up -d --build --wait --wait-timeout 180
docker compose ps
./scripts/smoke-backend.ps1
./scripts/load-catalog.ps1
docker compose down
```

Edit the untracked file before validation. Compose reads .env for interpolation. The scripts read the two ECOMMERCE_SEED_*_PASSWORD variables from the current process. Use a secret manager or interactive prompt. The smoke test clears the demo cart, creates a COD order and records a simulated cash return on a loopback development instance. Stopping Compose retains the named volume. Use separate projects for new rehearsals and keep production data isolated.

## Native and production configuration

Copy config/application.example.properties to the ignored config/application.properties. Supply the inputs below and run the packaged JAR from the project root. Activate dev only for development. For production use separately provisioned MySQL, the [migration procedure](DATABASE_MIGRATION.md), TLS termination and managed secrets. Copy config/application-prod.example.properties to config/application-prod.properties, activate prod, keep development fixtures disabled, and review CORS and proxy trust. The local Compose topology targets development.

| Environment input | Purpose |
|---|---|
| ECOMMERCE_DB_URL, ECOMMERCE_DB_USERNAME, ECOMMERCE_DB_PASSWORD | JDBC URL, schema-scoped identity and password. Compose supplies its internal JDBC URL. |
| MYSQL_ROOT_PASSWORD | Local MySQL initialization only. The API receives a separate account. |
| ECOMMERCE_SECURITY_JWT_SECRET | Base64 signing key with at least 32 random bytes |
| ECOMMERCE_SECURITY_ALLOWED_ORIGINS, ECOMMERCE_SECURITY_ACCOUNT_URL | Explicit browser origins and optional HTTPS account destination |
| ECOMMERCE_MAIL_HOST, ECOMMERCE_MAIL_PORT, ECOMMERCE_MAIL_USERNAME, ECOMMERCE_MAIL_PASSWORD | SMTP with mandatory STARTTLS. Real delivery requires authorized provider access. |
| ECOMMERCE_CLOUDINARY_URL | External Cloudinary configuration |
| ECOMMERCE_SEED_ENABLED, ECOMMERCE_SEED_ADMIN_PASSWORD, ECOMMERCE_SEED_CUSTOMER_PASSWORD | Opt-in local dev fixtures, default schema ecommerce_dev |

Use a separate disposable database for the [coverage verification](../testing/PHASE_6_TEST_REPORT.md). The Flyway test lifecycle cleans the dedicated test schema. Keep application data outside its scope.

## Monitoring and automation

GET /api/actuator/health/liveness checks process state. Readiness at /api/actuator/health/readiness includes MySQL. Public probes hide details. Administrators can inspect /api/actuator/metrics and named metrics. Monitor HTTP latency and errors, JVM pressure, database pool saturation, inventory reconciliation, notification backlog and image deletion retries. Correlate structured HTTP logs by request identifier, route, status and duration. Restrict management access at the network edge too.

The Actions workflow runs the Maven verification and advisory gates, uploads reports, validates Compose, builds the non-root image and exercises the disposable customer/admin journey. CI uses disposable credentials. Check the [Compose configuration command](https://docs.docker.com/reference/cli/docker/compose/config/) and [Actuator reference](https://docs.spring.io/spring-boot/reference/actuator/endpoints.html) when changing runtime policy.

## Backup and recovery

Quiesce writes and scheduled processors, verify the schema and host and create a consistent snapshot with a restricted backup identity. Use secure login paths, encrypted storage, checksums, UTC timestamps, access controls and a tested retention policy. Dumps contain personal data, hashes and session records. Back up external assets and secret configuration separately under operator control.

```sh
mysqldump --login-path=backup --single-transaction --no-tablespaces --set-gtid-purged=OFF --skip-add-drop-table ecommerce_dev > fresh-backup.sql
mysql --login-path=restore --database=ecommerce_restore_test < fresh-backup.sql
```

Create a fresh restore database on a separate isolated instance first. Reject any destination with existing tables. Check Flyway history, order counts and values by currency, stock movements, notification counts and ownership. Rehearse startup with jobs and outbound integrations disabled. Revoke restored sessions and reconcile financial records and event leases before cutover. A failed restore requires a new empty target. Measure recovery objectives for the actual environment before promising a service level.
