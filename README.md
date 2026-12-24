# Ecommerce API

Java 21 and Spring Boot 4.1.4 ecommerce backend being developed into version 2.0. The original project includes catalog, account registration, cart, favourites, coupons, checkout and demonstration payment operations. Phases 1–7 implement authentication, domain-oriented modules, a typed versioned API, database migrations, core commerce workflows, reliable notifications, audit, business reporting verification and reproducible backend operations. The [earlier EcommerceSpringBoot project](https://github.com/AbdulrhmanHelmy/EcommerceSpringBoot) is the initial portfolio implementation.

## Architecture

```mermaid
flowchart LR
  Client --> Security[Spring Security and JWT]
  Security --> Controllers[REST controllers and DTOs]
  Controllers --> Services[Domain services]
  Services --> Repositories[Spring Data JPA]
  Repositories --> MySQL
  Services --> Mail[SMTP]
  Services --> Images[Cloudinary]
  Services --> Payment[Test and COD payment policies]
```

Controllers map HTTP requests to validated DTOs and service operations. Domain services enforce transactional rules, and Flyway owns the MySQL schema. The generated OpenAPI documentation is available at `/api/swagger-ui/index.html` when running locally with the example context path.

## Backend operations

See the [operations guide](docs/deployment/OPERATIONS_GUIDE.md) for Compose setup, native runtime, health probes, admin metrics, scenario scripts and isolated recovery. [Operations evidence](docs/project/PHASE_7_REPORT.md) records results.

## Development configuration

The development branch is codex/backend-v2. Use the Maven wrapper with Java 21.

Local runtime settings belong in the external, ignored config/application.properties file. The tracked [configuration example](config/application.example.properties) uses environment variables. The executable JAR excludes the local application configuration.

The backend requires MySQL, Cloudinary and SMTP configuration. The signing secret must be supplied externally. Use a dedicated disposable database for development tests; existing databases require the reviewed [database migration procedure](docs/deployment/DATABASE_MIGRATION.md) before startup.

Build the backend and run the default tests:

```powershell
./mvnw.cmd -B clean verify
```

The real-MySQL security suite is enabled by the dedicated test database environment variables described in [Phase 6 test report](docs/testing/PHASE_6_TEST_REPORT.md).

## Documentation

- [Module architecture](docs/architecture/MODULE_ARCHITECTURE.md)
- [Database design](docs/architecture/DATABASE_DESIGN.md)
- [Database migration](docs/deployment/DATABASE_MIGRATION.md)
- [Version 1 API reference](docs/api/API_REFERENCE.md)
- [API error contract](docs/api/ERROR_CONTRACT.md)
- [Phase 7 operations evidence](docs/project/PHASE_7_REPORT.md)
- [Phase 6 completion report](docs/project/PHASE_6_REPORT.md)
- [Phase 6 tests and coverage](docs/testing/PHASE_6_TEST_REPORT.md)
- [Phase 5 completion report](docs/project/PHASE_5_REPORT.md)
- [Phase 5 tests](docs/testing/PHASE_5_TEST_REPORT.md)
- [Notification delivery](docs/architecture/NOTIFICATION_DELIVERY.md)
- [Reporting and audit](docs/architecture/REPORTING_AND_AUDIT.md)
- [Phase 4 completion report](docs/project/PHASE_4_REPORT.md)
- [Phase 4 tests](docs/testing/PHASE_4_TEST_REPORT.md)
- [Order lifecycle](docs/architecture/ORDER_LIFECYCLE.md)
- [Inventory management](docs/architecture/INVENTORY_MANAGEMENT.md)
- [Payment lifecycle](docs/architecture/PAYMENT_LIFECYCLE.md)
- [Coupon rules](docs/architecture/COUPON_RULES.md)
- [Phase 3 completion report](docs/project/PHASE_3_REPORT.md)
- [Phase 3 test report](docs/testing/PHASE_3_TEST_REPORT.md)
- [Phase 2 completion report](docs/project/PHASE_2_REPORT.md)
- [Phase 2 dependency review](docs/security/PHASE_2_DEPENDENCY_REVIEW.md)
- [Phase 1 security model](docs/security/SECURITY_MODEL.md)
- [Authentication API](docs/api/AUTHENTICATION.md)
- [Security configuration](docs/deployment/SECURITY_CONFIGURATION.md)
- [Dependency review](docs/security/DEPENDENCY_REVIEW.md)
- [Phase 1 report](docs/security/PHASE_1_REPORT.md)
- [Implementation roadmap](docs/project/ROADMAP.md)
- [Implementation status](docs/project/IMPLEMENTATION_STATUS.md)
- [Prioritized issue register](docs/audit/ISSUE_REGISTER.md)
- [Phase 0 current-state audit](docs/audit/CURRENT_STATE.md)
- [Phase 0 endpoint inventory](docs/audit/API_INVENTORY.md)
- [Phase 0 security audit](docs/audit/SECURITY_AUDIT.md)
- [Phase 0 business logic audit](docs/audit/BUSINESS_LOGIC_AUDIT.md)
- [Phase 0 database audit](docs/audit/DATABASE_AUDIT.md)
