# Existing REST inventory

All routes below are controller-relative; the observed local runtime prefix is /api. P = public, U = USER or ADMIN, A = ADMIN, D = unmatched deny by security configuration. These are intended static matcher results; runtime authorization needs regression tests. Most successful calls return HTTP 200 with message and untyped data; verification and cleanup return strings.

| Method | Route | Access | Inputs / operation |
|---|---|---|---|
| POST | /auth/login | P | UserDTO; JWT |
| POST | /auth/register | P | UserDTO; email |
| GET | /auth/verify | P | token; verification text |
| GET | /admin/deleteTokens | D | Delete expired tokens |
| GET | /user | U | Current User entity |
| GET | /cart | U | Get/create cart |
| POST | /cart | U | productId, quantity |
| POST | /cart/remove | U | productId |
| POST | /cart/update | U | productId, quantity |
| POST | /cart/clear | U | Clear |
| GET | /favourite | U | Get/create list |
| POST | /favourite/add | U | productId |
| POST | /favourite/remove | U | productId |
| DELETE | /favourite | U | Clear |
| GET | /categories | P | List |
| GET | /categories/{id} | P | Category |
| GET | /categories/search | P | name |
| GET | /categories/{id}/products | P | Category (products ignored in JSON) |
| POST | /categories/admin | A | CategoryDto |
| PUT | /categories/admin/{id} | A | CategoryDto |
| DELETE | /categories/admin/{id} | A | Delete |
| GET | /product | P | page=0, size=15; list content |
| GET | /product/category | P | categoryName, page, size |
| GET | /product/{id} | P | Product |
| POST | /product/admin | A | ProductDto |
| PUT | /product/admin/{id} | A | ProductDto |
| DELETE | /product/admin/{id} | A | Delete |
| POST | /product/admin/img/{id} | A | multipart image |
| DELETE | /product/admin/img/{id}/{imgId} | A | Delete image |
| POST | /admin/coupon | A | CouponDto |
| GET | /admin/coupon | A | List |
| GET | /admin/coupon/{id} | A | Coupon |
| GET | /admin/coupon/code | A | code |
| PUT | /admin/coupon/{id} | A | CouponDto |
| POST | /orders/checkout | U | OrderDTO |
| GET | /orders/all | A | Method-level ADMIN; currently own orders |
| GET | /orders/{id} | U | Owner or ADMIN service check |
| PUT | /orders/{id}/cancel | U | Owner or ADMIN |
| PUT | /orders/{id}/update | U | Owner or ADMIN; OrderDTO |
| DELETE | /orders/{id} | U | Owner or ADMIN |
| POST | /payment/test | U | orderId; owner or ADMIN via order service |

Swagger UI /swagger-ui.html (configured), /swagger-ui/** and /v3/** are documentation-related; exact entrypoint accessibility needs testing. Actuator is present but no explicit policy exists for it. No customer order history, refresh/logout, recovery, customer coupon validation, order fulfilment, refund, reporting or shipping administration routes exist.

No DTO has Bean Validation constraints; no controller uses @Valid. API_Response wraps persistence entities with Object and discards pagination metadata. ControllerAspect catches Throwable and leaks exception messages in 500 responses; string-returning methods may also have incompatible intercepted error return values. Binding errors and filter failures occur outside its coverage. OpenApiConfig uses overlapping regex rules and omits some authenticated routes. Establish one authorization policy and versioned OpenAPI contracts with typed response DTOs in phases 1–2.
