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

## EthioDeploy Free Tier

Select codex/backend-v2, repository root, Dockerfile build, image entrypoint, Java 21, 256 MiB and HTTP port 3000. Remove stale configuration paths and loopback bind overrides. The embedded template supplies the base settings. For this image set SPRING_PROFILES_ACTIVE=prod and explicitly disable API documentation with SPRINGDOC_APIDOCS_ENABLED=false and SPRINGDOC_SWAGGERUI_ENABLED=false because the native production overlay is external.

| Dashboard variable | Value or requirement |
|---|---|
| PORT | 3000 (native fallback 8080, Compose explicitly selects 8080) |
| SPRING_CONFIG_LOCATION | file:/app/config/application.properties |
| ECOMMERCE_DB_URL | jdbc:mysql://HOST:3306/SCHEMA?sslMode=VERIFY_IDENTITY using the Enzonic DNS name and assigned port |
| ECOMMERCE_DB_USERNAME, ECOMMERCE_DB_PASSWORD | Dedicated schema credentials with migration privileges. Allow hosting egress and provision a trusted CA chain. |
| ECOMMERCE_SECURITY_JWT_SECRET | Standard Base64 of at least 32 random bytes. JwtService decodes and checks length on startup. |
| ECOMMERCE_SECURITY_ALLOWED_ORIGINS | Comma-separated exact browser origins or empty until integration |
| ECOMMERCE_SECURITY_ACCOUNT_URL | Optional HTTPS account page, omit until available |
| ECOMMERCE_CLOUDINARY_URL | Private Cloudinary connection URL |
| ECOMMERCE_MAIL_HOST, ECOMMERCE_MAIL_PORT | smtp.gmail.com and 587 with required STARTTLS |
| ECOMMERCE_MAIL_USERNAME, ECOMMERCE_MAIL_PASSWORD | Gmail address and app password |
| ECOMMERCE_SEED_ENABLED | false. Omit both demo passwords. |

Rehearse V1 through V4 on disposable MySQL first. Confirm provider version, DDL privileges and TLS connectivity before following the migration procedure. Hibernate validates the migrated schema. Back up and test restoration before rollout.

Use a private runtime env file outside the checkout with disposable credentials and an empty isolated schema. Run from a clean checkout.

    docker build -t ecommerce:trial .
    docker run --rm --entrypoint cat ecommerce:trial /app/config/application.properties | diff config/application.example.properties -
    docker run -d --name ecommerce-trial --memory=256m --memory-swap=256m --env-file ../trial.env -p 127.0.0.1:3000:3000 ecommerce:trial
    curl -fsS http://127.0.0.1:3000/api/actuator/health/readiness
    curl -fsS http://127.0.0.1:3000/api/actuator/health/liveness
    docker stats ecommerce-trial
    docker exec ecommerce-trial cat /sys/fs/cgroup/memory.peak

Configure anonymous HTTP GET readiness every 30 seconds with 5 seconds timeout, 180 seconds startup grace and three retries. Expect HTTP 200 and UP without details. Readiness includes MySQL. Use liveness for process checks. Inspect image layers with a secret scanner before promotion and check Flyway history for four successful versions.

For missing resources check dashboard location overrides. For 503 check database reachability, CA trust and migration status. For exit 137 check OOMKilled and cgroup peak during startup, uploads and concurrent requests. The 96 MiB heap leaves native allocations, metaspace and buffers outside the heap budget. Serial GC and limited threads reduce overhead. Monitor job delays with one scheduler and connection waits with four connections. Retain eager schema validation.

For rollback stop traffic and restore the prior verified image digest with its matching environment only after confirming schema compatibility. Otherwise keep traffic paused and rehearse recovery from backup into a separate schema before switching connections.
