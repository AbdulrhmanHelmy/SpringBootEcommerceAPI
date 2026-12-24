# Domain-oriented modular monolith

The application remains a single Spring Boot deployment backed by MySQL. Phase 2 replaces the former technical-layer packages with vertical domain packages.

| Package | Responsibility |
|---|---|
| auth | Authentication API, account registration and recovery, JWT signing/parsing, request authentication, session and challenge lifecycle, mail delivery and cleanup |
| user | User entity, role, identity repository, current-user and profile operations |
| catalog | Categories, products, images, catalog queries and administration, image provider adapter |
| cart | Cart aggregate, line items, authenticated cart operations |
| wishlist | Favourite-list persistence and authenticated wishlist operations |
| promotion | Coupon administration and eligibility calculation |
| order | Order and line items, checkout, ownership, admin order listing and existing lifecycle |
| payment | Payment entity, demonstration and COD lifecycle, reconciliation |
| notification | Transactional event outbox, retry and dead-letter processing, customer inbox |
| audit | Transactional audit entries and administrative access |
| reporting | Read-only administrative sales and order reports |
| common | Response envelopes, paging, typed errors, correlation, request logging and versioned route conventions |
| configuration | CORS, OpenAPI and scheduled background job configuration |

```mermaid
flowchart LR
    Client --> Security[Authentication and authorization]
    Security --> API[Domain controllers]
    API --> Services[Domain application services]
    Services --> Repos[Domain repositories]
    Repos --> DB[(MySQL)]
    Services --> DTO[Immutable API responses]
    DTO --> Client
    Auth[auth] --> Mail[SMTP]
    Catalog[catalog] --> Media[Cloudinary]
```

Controllers validate input and delegate to the corresponding application service. They neither access repositories nor consume persistence entities. Services construct immutable response records while transactions are active; open-in-view is disabled. Request validation occurs at the HTTP boundary and business services continue to enforce ownership and domain rules.

```mermaid
flowchart TD
    auth --> user
    cart --> user
    cart --> catalog
    wishlist --> user
    wishlist --> catalog
    order --> user
    order --> cart
    order --> catalog
    order --> promotion
    payment --> order
```

The diagram depicts application-service dependencies. JPA models still have cross-domain relationships, particularly orders and payments, categories and products, and products referenced by carts and wishlists. The payment relationship is created through the existing order aggregate cascade. Authentication accesses user persistence directly to ensure user-row locking remains a single transaction boundary. Repository ownership is otherwise local to each domain. This incremental approach preserves existing table and entity names and avoids introducing a migration during the API phase.

Architecture tests enforce no controller repository or entity dependencies, no shared-code dependence on business packages, no business-module dependence on authentication internals, and repository ownership with the explicit auth/user identity exception.

The next phase must establish version-controlled database schema migrations, constraints, monetary representation, and query/locking strategies. Phase 2 preserves historical JPA entity names and most core business flows; transaction semantics and state invariants receive dedicated treatment in Phases 3–4. The new API boundary does not depend on lazy serialization or persistence-model JSON.
