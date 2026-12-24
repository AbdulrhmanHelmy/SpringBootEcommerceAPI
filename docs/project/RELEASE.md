# Ecommerce API 2.0 backend release

REL-01 is P2 and depends on FE-01. The release gate requires Maven verification, JaCoCo, dependency screening, a clean container startup with MySQL, route comparison and the seeded customer/admin scenario. Verify the green run for the exact main revision before using its image. The deployment target for this review is a disposable Compose environment.

## Image and demonstration

Open GitHub Actions, select Backend verification for the main push and download the ecommerce-api-linux-amd64 artifact for the required commit. Extract the ZIP and run these commands from the extracted directory on Linux with Docker Engine.

    sha256sum -c ecommerce-api.tar.gz.sha256
    docker load -i ecommerce-api.tar.gz
    docker image inspect ecommerce-api:local --format '{{.Config.User}} {{.Config.Labels}}'

Check user 10001:10001 and match the revision label with the run. The archive includes the local Compose tag and a commit-specific sha- tag. GitHub retains artifacts for a limited period. To rebuild, use docker compose build api at the matching checkout.

From the repository root, prepare a new local environment using the [operations guide](../deployment/OPERATIONS_GUIDE.md). Enable the development fixtures, supply distinct demo account passwords and pass those same passwords into the PowerShell process for the smoke script. Compose reads .env automatically. PowerShell requires its own environment variables.

    docker compose up -d --no-build --wait --wait-timeout 180
    ./scripts/smoke-backend.ps1
    docker compose down

For a live walkthrough, show readiness and the demo book, run the [integration journey](../api/INTEGRATION.md), then inspect the returned order and reconciliation through the admin API. Keep authorization headers off screen. The demo records cash collection and a confirmed refund. It uses local notifications and fixture provider settings.

## Changes and upgrade

Compared with the phase 4 main branch, this release adds scheduled delivery, audit history, commerce reports, MySQL regression coverage, reproducible operations, development fixtures and a versioned API snapshot. Nimbus verifies signed HS256 access tokens. Refresh rotation and session invalidation remain server-side. Back up the database and rehearse the restore before upgrades. Apply Flyway through startup and verify readiness before routing requests. For rollback, use a compatible prior image and schema or restore the tested backup into a separate instance and reconcile subsequent writes.

## Engineering case study

A checkout retry could create duplicate purchases and repeated stock deductions. The service binds a request key to the customer checkout and persists the order within the transaction. The release journey submits the same checkout twice, compares order identifiers and checks stock after a confirmed return. Real MySQL tests exercise competing purchases and migration of older data.

```mermaid
sequenceDiagram
    participant Customer
    participant API
    participant MySQL
    participant Admin
    Customer->>API: Checkout with idempotency key
    API->>MySQL: Commit order and inventory changes
    Customer->>API: Repeat checkout with same key
    API-->>Customer: Existing order
    Admin->>API: Ship, collect cash and deliver
    API->>MySQL: Record order and notification
    Admin->>API: Confirm refund and return
    API->>MySQL: Restore stock and record movement
```

The [architecture diagram](../../README.md#architecture) shows the module boundaries. The [operations report](PHASE_7_REPORT.md) records 140 passing local cases, four local Docker skips, 95.69% line coverage, 85.17% branch coverage and an isolated MySQL restore. The 100-request catalog sample measured 47.72 ms p95 on loopback. No public traffic, external SMTP, Cloudinary account or live money movement was part of this review.

## Portfolio summary

Built a Java 21 and Spring Boot ecommerce backend with 66 versioned REST paths, transactional inventory, idempotent checkout and role-based reporting. Verified customer and administrator workflows against MySQL and automated container checks with GitHub Actions.
