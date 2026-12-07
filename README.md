# Spring Boot Ecommerce API

A Java 21 and Spring Boot REST API with a product catalog, carts, wishlists, coupons, and orders. This is the more complete implementation in this portfolio. The [earlier EcommerceSpringBoot project](https://github.com/AbdulrhmanHelmy/EcommerceSpringBoot) has product, category, cart, and user controllers. This repository also contains dedicated authentication, email verification, favorites, order, coupon, and payment code.

## Architecture

```mermaid
flowchart LR
  Client --> Filter["Spring Security and JWT filter"]
  Filter --> Controllers["REST controllers and DTOs"]
  Controllers --> Services["Domain services"]
  Services --> Repositories["Spring Data JPA repositories"]
  Repositories --> MySQL
  Services --> Mail["SMTP verification mail"]
  Services --> Images["Cloudinary product images"]
  Services --> Payment["Test payment strategy"]
```

Controllers map HTTP requests to DTOs and service operations. Services apply application rules and work with JPA repositories. Controllers return API response DTOs and HTTP statuses. Spring Security applies JWT-based access rules, and OpenAPI config describes the API for Swagger UI.

```mermaid
erDiagram
  USER ||--o{ SESSION : has
  USER ||--o| EMAIL_VERIFICATION_TOKEN : receives
  USER ||--o| CART : owns
  USER ||--o| FAV_LIST : owns
  CART ||--o{ CART_ITEM : contains
  PRODUCT ||--o{ CART_ITEM : references
  CATEGORY ||--o{ PRODUCT : groups
  PRODUCT ||--o{ IMAGE : has
  USER ||--o{ CUSTOMER_ORDER : places
  CUSTOMER_ORDER ||--o{ ORDER_ITEM : contains
  PRODUCT ||--o{ ORDER_ITEM : references
  COUPON o|--o{ CUSTOMER_ORDER : discounts
  CUSTOMER_ORDER ||--o| PAYMENT : records
  USER ||--o{ PAYMENT : makes
```

## Endpoint reference

Paths below are controller mappings relative to the configured context path.

| Area | Methods and paths |
| --- | --- |
| Accounts | `POST /auth/register`, `POST /auth/login`, `GET /auth/verify`, `GET /user` |
| Products | `GET /product`, `GET /product/category`, `GET /product/{id}` |
| Product administration | `POST /product/admin`, `PUT /product/admin/{id}`, `DELETE /product/admin/{id}`, `POST /product/admin/img/{id}`, `DELETE /product/admin/img/{id}/{imgId}` |
| Categories | `GET /categories`, `GET /categories/{id}`, `GET /categories/search`, `GET /categories/{id}/products` |
| Category administration | `POST /categories/admin`, `PUT /categories/admin/{id}`, `DELETE /categories/admin/{id}` |
| Cart | `GET /cart`, `POST /cart`, `POST /cart/remove`, `POST /cart/update`, `POST /cart/clear` |
| Favorites | `GET /favourite`, `POST /favourite/add`, `POST /favourite/remove`, `DELETE /favourite` |
| Orders | `POST /orders/checkout`, `GET /orders/all`, `GET /orders/{id}`, `PUT /orders/{id}/cancel`, `PUT /orders/{id}/update`, `DELETE /orders/{id}` |
| Coupons | `GET /admin/coupon`, `POST /admin/coupon`, `GET /admin/coupon/{id}`, `PUT /admin/coupon/{id}`, `GET /admin/coupon/code` |
| Demonstration payment | `POST /payment/test` |

Catalog reads are public. Signed-in customers use a bearer token for cart, favorites, and order workflows. Catalog writes and coupon administration require the admin role. Order listing at `/orders/all` also has an explicit admin method check.

The payment strategy persists a simulated payment with method `TEST`. The repository contains no payment-gateway adapter and the test refund method is a stub.

## Local development

Install JDK 21, start a local MySQL database, and configure the following values in the shell or IDE run configuration. Use only development credentials.

| Setting | Purpose |
| --- | --- |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | MySQL JDBC URL and credentials. |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Local schema policy. Use `update` only for a disposable development database. |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | SMTP connection for verification email. Configure SMTP authentication and TLS according to your provider. |
| `CLOUDINARY_URL` | Cloudinary connection for product images. |
| `SERVER_SERVLET_CONTEXT_PATH` | Set to `/api` locally to match the verification link's hardcoded path. |

```sh
./mvnw spring-boot:run
./mvnw test
./mvnw package
```

On Windows, use `mvnw.cmd`. Open `http://localhost:8080/api/swagger-ui/index.html` with the context path above. The existing Spring context test needs application configuration. The mail link also embeds the local host and port. Before deploying, externalize the signing key and verification URL, rotate any signing key used outside local development, and verify authorization for each order action.
