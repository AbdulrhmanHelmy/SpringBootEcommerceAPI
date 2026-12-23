# Database audit

Current schema is inferred from JPA mappings. The live database was not queried or changed. Hibernate ddl-auto=update is enabled locally and no Flyway migration is tracked.

```mermaid
erDiagram
 USER ||--o{ SESSION : owns
 USER ||--o| EMAIL_VERIFICATION_TOKEN : verifies
 USER ||--o| CART : owns
 USER ||--o| FAV_LIST : owns
 CART ||--o{ CART_ITEM : contains
 PRODUCT ||--o{ CART_ITEM : referenced
 FAV_LIST ||--o{ PRODUCT : mapped_membership
 CATEGORY ||--o{ PRODUCT : groups
 PRODUCT ||--o{ IMAGE : owns
 USER ||--o{ ORDERS : places
 ORDERS ||--o{ ORDER_ITEM : contains
 PRODUCT ||--o{ ORDER_ITEM : referenced
 COUPON o|--o{ ORDERS : applied
 ORDERS ||--o| PAYMENT : records
 USER ||--o{ PAYMENT : owns
```

Declared mappings: 13 entities, identity identifiers, category name unique, verified flag nonnull; one-to-one associations imply uniqueness in generated schema but need verification. Most mandatory columns lack nullable=false or checks; user email, coupon code and verification token lack declared uniqueness. No explicit indexes or @Version. Cart item uniqueness by cart/product absent. Wishlist one-to-many membership risks generated unique product links across users; verify generated join schema. Order/user/coupon relations and line product references are live entities; price alone is snapshotted. Category cascades ALL to products, Product cascades ALL and orphan removal to images, Cart and Order cascade to lines, Order cascades to Payment. Deletion may break references or lose financial history.

Product.price, Order.totalAmount, OrderItem.price, Coupon.discountValue/minOrderValue, Payment.amount and User.balance use Double. Role, OrderStatus and DiscountType rely on ordinal persistence while payment method/status use STRING. Payment date is LocalDateTime but repository methods use java.util.Date. No consistent creation/update timestamps; payment date and session/token lifecycle timestamps exist. Eager cart items, wishlist products and images plus default eager to-one links can inflate result sets; N+1 risk is static, query counts unmeasured.

Migration acceptance requires a read-only inventory and backup of the actual legacy schema with owner approval for any migration, reconciliation of invalid/duplicate records, a versioned baseline for existing/new databases, decimal and enum conversion preserving values, foreign keys and constraints, verified indexes and repeatable MySQL Testcontainers tests. Establish deterministic lock ordering and bounded transactional operations for checkout, cancellation, coupon and payment. Use explain plans and query-count assertions for hot endpoints. Never delete or overwrite an existing database without approval.
