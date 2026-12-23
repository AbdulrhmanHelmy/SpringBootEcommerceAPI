# Phase 4 domain workflows

The core commerce domains now have dedicated public and administrative contracts for searchable catalog identifiers, stock movements, cart totals, persistent wishlists, customer checkout history, order state transitions, returns, coupon validation, test and cash-on-delivery payments, customer profiles and shipping addresses.

V3 is additive for existing data. It assigns SKU/slug identifiers, establishes inventory opening records, and adds checkout idempotency, shipment tracking, saved addresses, return status and durable image deletion cleanup records. Product deletion is restricted when existing orders, carts or wishlists refer to the product. Image cleanup runs after database commit and can be retried by an administrator; uploaded images are scheduled for compensation on database rollback.

The final real-MySQL build passed 41 tests with zero failures or errors; four Docker-dependent scenarios were skipped and their local equivalents passed. OSV reported zero affected components among 171 resolved coordinates.

The [order lifecycle](../architecture/ORDER_LIFECYCLE.md), [inventory management](../architecture/INVENTORY_MANAGEMENT.md), [coupon rules](../architecture/COUPON_RULES.md), [payment lifecycle](../architecture/PAYMENT_LIFECYCLE.md) and [test report](../testing/PHASE_4_TEST_REPORT.md) describe the implemented rules and verification. The payment gateway sandbox and signed webhooks remain dependent on a configured provider account; no live financial transaction was attempted. The original database requires the approved migration procedure before deployment.

The project owner authorized publication and merge to main after verification. Five roadmap phases remain, with Phase 5 awaiting approval.
