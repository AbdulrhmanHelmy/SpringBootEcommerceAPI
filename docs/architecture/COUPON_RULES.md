# Coupon rules

A coupon applies a fixed or percentage discount to the server-derived subtotal, subject to expiry, minimum subtotal and total redemption limit. Discounts are rounded to two decimals and capped at the subtotal. A signed-in customer can request an eligibility quote without consuming a redemption; checkout validates again with the coupon locked.

Reapplication of the recorded coupon is idempotent. Replacement locks the previous and new coupon in identifier order, releasing the prior redemption only when the new one is eligible. Clearing a coupon releases the redemption and restores the original subtotal. Orders and payments retain matching totals. Cancellation releases the redemption exactly once. The coupon code, type, value and realized discount are captured on the order to preserve history independently of administrative coupon edits.
