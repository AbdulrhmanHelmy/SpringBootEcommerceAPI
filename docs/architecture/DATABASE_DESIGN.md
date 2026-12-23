# Database design

MySQL 8.4 and Flyway own the schema lifecycle. Hibernate validates mappings during startup. Monetary values use DECIMAL(19,2) and Java BigDecimal with HALF_UP rounding. Order lines capture the product name, currency and unit price at checkout. Orders capture the applied coupon terms, currency and discount; payments share the order currency and total.

```mermaid
erDiagram
    USER ||--o| CART : owns
    CART ||--o{ CART_ITEM : contains
    PRODUCT ||--o{ CART_ITEM : references
    USER ||--o| FAV_LIST : owns
    FAV_LIST ||--o{ FAV_LIST_PRODUCTS : contains
    PRODUCT ||--o{ FAV_LIST_PRODUCTS : references
    CATEGORY ||--o{ PRODUCT : groups
    PRODUCT ||--o{ IMAGE : has
    USER ||--o{ ORDERS : places
    ORDERS ||--o{ ORDER_ITEM : captures
    PRODUCT ||--o{ ORDER_ITEM : references
    COUPON o|--o{ ORDERS : applies
    ORDERS ||--o| PAYMENT : associates
    USER ||--o{ PAYMENT : owns
    USER ||--o{ SESSION : authenticates
    USER ||--o| EMAIL_VERIFICATION_TOKEN : verifies
```

Unique keys protect email, coupon code, cart and wishlist ownership, their product membership pairs, payment order ownership and token hashes. Foreign keys restrict deletion of referenced records. Checks enforce positive quantities, nonnegative money and stock, bounded coupon usage and valid session dates. Indexes support catalog pages, order ownership/status, payment status/date, and session revocation and expiry.

Aggregate versions protect mutable users, products, carts, wishlists, coupons and orders. Transactional mutations lock the owner row, then order where applicable, products in identifier order, and coupon rows in identifier order. Checkout and cancellation keep stock, discounts, order and payment changes in the same database transaction. Catalog category and product references are restrictive. Bulk session revocation updates its lifecycle and audit timestamps.

All entity tables include UTC creation and update timestamps. Legacy rows receive migration-time timestamps where no historical timestamp exists. Sessions and payments use their existing start/date values for creation. The legacy checkout name, currency and coupon terms are reconstructed from available catalog and coupon data because the earlier schema did not store historical values.

V3 adds product SKU and slug uniqueness, an inventory movement ledger, checkout idempotency and shipment tracking, customer-owned shipping addresses and image cleanup operations. Product identifiers remain in historical inventory movements even when a product has been removed from the active catalog.

V4 adds notification outbox and customer inbox with a unique event reference, append-only audit entries and payment settlement/refund timestamps. Indexes cover due outbox events, lease expiry, customer unread state, audit resource lookup, chronological order counts and payment reporting.
