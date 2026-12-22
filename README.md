# Ecommerce API

Java 21 and Spring Boot 4.1.4 ecommerce backend being developed into version 2.0. The original project includes catalog, account registration, cart, favourites, coupons, checkout and demonstration payment operations. Phases 1 and 2 implement the new authentication lifecycle, domain-oriented modules, typed versioned API, validation and bounded pagination.

## Development configuration

The development branch is codex/backend-v2. Use the Maven wrapper with Java 21.

Local runtime settings belong in the external, ignored config/application.properties file. The tracked [configuration example](config/application.example.properties) uses environment variables. The executable JAR excludes the local application configuration.

The backend requires MySQL, Cloudinary and SMTP configuration. The signing secret must be supplied externally. Use a dedicated disposable database for development tests; existing databases require the reviewed schema migration before running the new security model.

Build the backend and run the default tests:

```powershell
./mvnw.cmd -B clean verify
```

The real-MySQL security suite is enabled by the dedicated test database environment variables described in [Phase 2 test report](docs/testing/PHASE_2_TEST_REPORT.md).

## Documentation

- [Module architecture](docs/architecture/MODULE_ARCHITECTURE.md)
- [Version 1 API reference](docs/api/API_REFERENCE.md)
- [API error contract](docs/api/ERROR_CONTRACT.md)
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
