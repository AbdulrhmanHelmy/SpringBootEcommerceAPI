# Administrative reporting and audit

Business reports accept a UTC date interval with an inclusive start, exclusive end and a maximum span of 366 days. The product ranking is bounded to 1–50 entries. Only administrators may access reports or audit entries. Reporting reads persisted MySQL data in a read-only transaction.

- Order counts group orders created in the requested interval by current state.
- Daily payment movements group recorded settlement and refund amounts by date, currency and method. Net equals settlements minus refunds. TEST and CASH_ON_DELIVERY are separate, and currency values are never combined. A historical payment without its original event timestamp is backfilled using the available payment date or update timestamp by V4; those legacy dates have limited historical precision.
- Product rankings aggregate quantities and gross line value from historical order-line prices for currently paid, noncanceled and nonreturned orders created in the interval. Gross line value is before order-level coupon discounts.
- Audit entries include actor ID when authenticated, action, resource type, resource identifier and UTC time. Account actions, catalog/category/image changes, coupon changes, order events, payment methods, profile/address updates and administrative notification retries are recorded transactionally. No sensitive request payload is stored.

The report reflects application-recorded payment states, including demonstration and manual COD records. The system has no external gateway ledger to reconcile. The phase 4 inventory endpoints remain the source of low-stock and inventory reconciliation reports.
