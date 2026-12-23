# Order lifecycle

Checkout validates the cart, availability, stock and single currency. A READ COMMITTED transaction locks the owning user, then products in ascending identifier order, and affected coupons. It stores order-line and coupon snapshots, allocates stock, creates a pending payment and clears the cart. The optional Idempotency-Key header is scoped to the authenticated user and bound to a SHA-256 fingerprint of the request. Retrying the same key and payload returns the existing order; reuse with a different payload conflicts.

| Starting state | Allowed next state | Actor and conditions |
|---|---|---|
| NEW | PROCESSING | Administrator; paid demonstration or COD selected |
| NEW, PROCESSING | CANCELED | Owner or administrator; stock restored, coupon released, pending payment failed or demo payment refunded |
| PROCESSING | SHIPPED | Administrator; tracking number required |
| SHIPPED | DELIVERED | Administrator; payment collected |
| DELIVERED | RETURNED | Administrator; inspected returned goods and demo refund or confirmed manual cash refund |

Repeated cancellation, return or status confirmation is idempotent. Returned goods are restored only after the administrator confirms receipt. Delivered orders retain the coupon redemption because the original purchase was completed. Order addresses and coupon terms are editable only while NEW with a pending payment. Historical orders and products referenced by order lines are protected from deletion. Customers can list their own orders; administrators can list all orders.
