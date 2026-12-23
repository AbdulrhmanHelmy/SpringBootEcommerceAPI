# Business logic audit

## Checkout and inventory

OrderServiceIMPL.CheckOut builds an order and pending payment, loops over cart lines, reads stock, subtracts with ProductServiceImpl.UpdateTheStock, snapshots numeric price, applies a coupon, clears cart and saves records within a transaction. It does not reject empty carts, nonpositive quantities, unavailable products, mixed currencies or repeated checkout requests. Ordinary stock reads/writes have no locking or conditional update. Two transactions can both consume the same stock and overwrite the counter. Cart.addItem checks incoming quantity against stock rather than the cumulative quantity and accepts negative/zero additions. Cart.updateQuantity removes any nonpositive quantity; negative input is not rejected.

```mermaid
sequenceDiagram
    participant Customer
    participant Order
    participant Cart
    participant Product
    participant Coupon
    participant DB
    Customer->>Order: checkout
    Order->>Cart: get or create
    loop cart lines
        Order->>Product: read then subtract stock
        Order->>Order: snapshot price and quantity
    end
    opt coupon supplied
        Order->>Coupon: check and increment
    end
    Order->>Cart: clear
    Order->>DB: save order and pending payment
```

## Orders and payments

Order states enumerate NEW, PROCESSING, SHIPPED, DELIVERED, CANCELED. Only creation and arbitrary cancellation are implemented; update blocks shipped/delivered but permits canceled and paid orders. Repeated cancellation restores stock and decrements coupon usage every time. Paid cancellation marks payment REFUNDED and increases user balance without a real refund or a concurrency guard. Deleting any owned order erases history without explicit stock/coupon reconciliation; cascades may delete payment records. Admin all-orders delegates to current user's lookup. Customer history exists in service only.

The working-tree PaymentServiceImpl.pay sets payment method and saves the record, but does not mark paid or perform a provider operation. The controller returns a success message regardless of payment status. Strategies exist, but the endpoint invokes the service directly and TestPay.refund returns null. Several payment service methods return null/empty collections. No provider callbacks, idempotency, reconciliation, verified refunds or cash-on-delivery flow exist. Order total changes do not update payment amount.

## Coupons

CouponService.use checks threshold, expiry and max usage, increments a plain counter and returns percentage or fixed discount. Applying the same coupon repeatedly via order update compounds reductions and uses additional slots; replacement does not release old usage. Discount may exceed order amount or be negative with invalid input. cancel blindly decrements. Mutable codes/coupon settings alter historical references. No concurrent usage guard or unique database code.

## Catalog and customer features

Products support category-filtered paging and CRUD but lack SKU, slug, search, sorting, variants and robust availability constraints. Category product lookup fetches products but ignores them on serialization. Category deletion cascades products; image operations cross an external provider without compensation. Wishlist add/remove/clear find a list directly and can dereference null if GET was never called. Wishlist relation mapping is one-to-many despite products needing shared membership. UserService exposes no address/profile/account administration operations.

These are source-confirmed paths; concurrency and actual database consequences need MySQL integration tests. Phase 4 should implement invariant-preserving workflows after security, API and schema changes.
