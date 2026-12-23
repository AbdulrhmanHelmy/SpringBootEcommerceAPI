# Inventory management

The product row is the stock source of truth. Checkout and restoration use pessimistic row locking in a deterministic order and the stock check runs within the same transaction as inventory movement, order and coupon mutations. Cart addition checks cumulative requested quantity and availability. Cart totals are calculated on the server from current prices by currency.

Each product has a unique SKU and slug. The existing schema receives identifiers and a baseline movement in V3. New product creation, stock adjustments, checkout and restoration record signed movement quantities with the resulting balance and timestamp. Admin read endpoints expose paginated movements, low-stock products and reconciliation of the movement sum against the current stock. Historical movement records retain product identifiers after an unreferenced product is deleted.

Cart items reserve no stock. Checkout immediately allocates inventory and cancellation or approved returns restore it. This avoids a separate time-based reservation lifecycle in the current single-database application. Independently stocked products use their own SKU; introducing dependent variant groups requires catalog use cases and attribute definitions.
