# Version 1 REST API reference

The canonical path is /v1 under the configured context path. Local configuration uses /api, so the full local namespace is /api/v1. Previous unversioned routes are deprecated aliases to the same current contracts; update callers to use v1. Swagger UI and generated OpenAPI remain at /swagger-ui.html and /v3/api-docs under the servlet context. Authorization is enforced equally on aliases.

## Contracts

All request and response payloads use typed records, including the success envelope {message, data}. Collection data uses {items, page, size, count, totalElements, totalPages, first, last, sort}; pages are zero-based, default size 15, allowable size 1–100 and page 0–10,000. Results use stable ascending ID ordering; sort includes property and direction. Category product lookup returns {category, products} with a paged products response. User profile, payment, cart, wishlist, category, product, order and coupon responses contain only selected fields. Images expose id and secure delivery URL, not the separate provider identifier.

Use positive resource IDs. Product requests require name, nonnegative stock and decimal price (up to 12 integer digits and two fraction digits), availability and nested categoryDto with name. Currency defaults to EGP and uses a three-uppercase-letter format. Category names/descriptions and product names/descriptions are bounded at 255 characters. Coupon creation requires code, discount type/value, expiry, minimum order amount and positive maximum usage; updates accept partial fields. Percentages above 100 are rejected. Checkout requires address and primary phone; update allows optional fields. Quantity addition requires positive quantity and update accepts zero as removal. Full monetary storage and domain invariants are scheduled for database and core phases.

Image uploads accept JPEG and PNG validated from actual bytes, with a 5 MiB and 4096-by-4096 limit. Malformed or unsupported files are rejected before any provider call, and provider failure maps to 502. Existing Cloudinary HTTP delivery links are normalized to HTTPS when possible; unsafe other URLs are omitted (null). Provider deletion/compensation reliability remains a Phase 4 requirement.

## Authentication and customers

See [authentication API](AUTHENTICATION.md) for payload details and token rotation. Public = P, USER or ADMIN = U, ADMIN only = A. Owner checks also apply to order and payment resources.

| Method | Canonical relative path | Access | Success | Input |
|---|---|---|---|---|
| POST | /v1/auth/register | P | 202 | email/password/username |
| POST | /v1/auth/login | P | 200 | email/password |
| POST | /v1/auth/verify | P | 200 | token |
| POST | /v1/auth/verification/resend | P | 202 | email |
| POST | /v1/auth/password/forgot | P | 202 | email |
| POST | /v1/auth/password/reset | P | 200 | token/password |
| POST | /v1/auth/refresh | P | 200 | refresh token |
| POST | /v1/auth/logout | U | 204 | Bearer access JWT |
| GET | /v1/user | U | 200 | current user |
| DELETE | /v1/admin/verification/tokens/expired | A | 204 | cleanup |
| DELETE | /v1/admin/sessions/expired | A | 204 | cleanup |

## Catalog and promotion

| Method | Canonical relative path | Access | Success | Input |
|---|---|---|---|---|
| GET | /v1/categories | P | 200 | page/size |
| GET | /v1/categories/{id} | P | 200 | ID |
| GET | /v1/categories/search | P | 200 | name |
| GET | /v1/categories/{id}/products | P | 200 | ID/page/size |
| POST | /v1/categories/admin | A | 201 | category request |
| PUT | /v1/categories/admin/{id} | A | 200 | category request |
| DELETE | /v1/categories/admin/{id} | A | 204 | ID |
| GET | /v1/product | P | 200 | page/size |
| GET | /v1/product/category | P | 200 | categoryName/page/size |
| GET | /v1/product/{id} | P | 200 | ID |
| POST | /v1/product/admin | A | 201 | product request |
| PUT | /v1/product/admin/{id} | A | 200 | product request |
| DELETE | /v1/product/admin/{id} | A | 204 | ID |
| POST | /v1/product/admin/img/{id} | A | 200 | multipart image |
| DELETE | /v1/product/admin/img/{id}/{imgId} | A | 204 | IDs |
| POST | /v1/admin/coupon | A | 201 | coupon request |
| GET | /v1/admin/coupon | A | 200 | page/size |
| PUT | /v1/admin/coupon/{id} | A | 200 | partial coupon request |
| GET | /v1/admin/coupon/{id} | A | 200 | ID |
| GET | /v1/admin/coupon/code | A | 200 | code |

## Cart, wishlist, orders and payment

| Method | Canonical relative path | Access | Success | Input |
|---|---|---|---|---|
| GET | /v1/cart | U | 200 | current cart |
| POST | /v1/cart | U | 200 | productId/quantity |
| POST | /v1/cart/remove | U | 200 | productId |
| POST | /v1/cart/update | U | 200 | productId/quantity |
| POST | /v1/cart/clear | U | 200 | current cart |
| GET | /v1/favourite | U | 200 | current wishlist |
| POST | /v1/favourite/add | U | 200 | productId |
| POST | /v1/favourite/remove | U | 200 | productId |
| DELETE | /v1/favourite | U | 204 | clear |
| POST | /v1/orders/checkout | U | 201 | checkout request |
| GET | /v1/orders/all | A | 200 | page/size |
| GET | /v1/orders/{id} | U | 200 | owner or ADMIN |
| PUT | /v1/orders/{id}/cancel | U | 204 | owner or ADMIN |
| PUT | /v1/orders/{id}/update | U | 200 | optional fields; owner or ADMIN |
| DELETE | /v1/orders/{id} | U | 204 | owner or ADMIN |
| POST | /v1/payment/test | U | 200 | orderId; owner or ADMIN |

The test payment records TEST as the selected method and returns its actual status (typically PENDING); no provider payment is processed. Money is returned as JSON decimal numbers with two-digit scale in storage. Checkout records order currency, discountAmount, and order lines with productName and productCurrency snapshots. Coupon terms reflect checkout-time values. A mixed-currency or empty cart and insufficient stock return 409. Repeated cancellation is safe; historical orders with lines or payments cannot be deleted. Further state transition policies and customer history endpoints are planned for Phase 4. See [error contract](ERROR_CONTRACT.md) for error payload and status definitions.
