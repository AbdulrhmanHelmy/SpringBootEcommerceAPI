# Engineering roadmap

## Objectives and requirements

The backend must enable a customer storefront and administration dashboard with secure identities, searchable catalog, inventory, carts/wishlists, orders, payment/refund, promotions, profiles and addresses, notifications and analytics. Cross-cutting requirements are consistent resource authorization, transactional integrity, monetary precision, bounded concurrency, idempotency, auditable history, reproducible deployment and tested API contracts. Java 21, Spring Boot, MySQL and Maven remain the baseline. The frontend is separately gated.

Architecture direction is a domain-oriented modular monolith. Existing services already group by domain; migrate incremental vertical slices to auth, user, catalog, inventory, cart, wishlist, order, payment, promotion, notification, reporting, common and configuration as needed. Explicit application interfaces should protect real module boundaries without duplicating every class. One database and deployment simplify cross-domain transactions. Use ADRs for consequential decisions. Redis, RabbitMQ and an outbox require concrete measured or reliability requirements; no distributed infrastructure is planned by default.

## Sequential approval gates

| Phase / task | Priority | Dependencies | Acceptance criteria |
|---|---|---|---|
| P0-AUDIT | P0 | Existing Git | Inventory source, endpoints, models, history, risks, dependencies and baseline attempts; preserve working tree; register prioritized issues and limitations; obtain approval |
| P1-SECURITY | P0 | P0 approval | SEC-01–10, SEC-12 and DEP-01 verified with authentication and cross-resource regression tests; secret rotation, refresh/revocation, reset, abuse limits, CORS and error contracts |
| P2-API | P1 | P1 approval | API-01–05, SEC-11, DEP-02 and DEP-03; evaluated supported Spring release line and compatibility ADR; validated DTOs, centralized errors, versioning, module boundaries and documented OpenAPI; regression tests and compatibility documented |
| P3-DATABASE | P0 | P2 approval | DB-01–06 and SEC-13; Flyway clean and legacy authentication migration verified with MySQL, decimal precision, constraints, indexes and locking; existing data preserved |
| P4-DOMAINS | P0 | P3 approval | Implement inventory/cart first, then orders/coupon/payment and catalog/customer capabilities. CART, INV, ORD, COUPON, PAY, CAT and USER criteria verified with concurrency and rollback tests, state transitions and history |
| P5-ADVANCED | P2 | P4 approval | ADV-01 reliable notifications, audit and analytics, background processing; ADR and measured need for ADV-02 optional infrastructure |
| P6-TESTING | P1 | P5 approval | TEST-01 suite runs against real MySQL and covers security, contracts, critical invariants, concurrency and failures; at least 80% meaningful critical logic coverage or documented measured gap |
| P7-OPERATIONS | P1 | P6 approval | OPS-01 Docker Compose, CI, environment config, security scans, observability, load testing, backup/recovery and fresh reproducible deployment |
| P8-INTEGRATION | P2 | P7 approval | FE-01 finalized OpenAPI, auth/error/file upload docs, deterministic seeds and complete customer/admin integration journeys |
| P9-RELEASE | P2 | P8 approval | REL-01 final review, verified deploy/tests/scans, diagrams, case study, release notes, demo and truthful portfolio/CV content |

Testing begins in P1 and continues throughout. Every phase reports implementation, tests, build, security verification, criteria, modified files and blockers. Approval is required before entering the next phase. No frontend implementation until separately approved.
