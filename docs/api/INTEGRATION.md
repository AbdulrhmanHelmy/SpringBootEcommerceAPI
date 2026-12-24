# Backend integration

The [OpenAPI snapshot](openapi.json) uses the relative server /api. Use the 66 /v1 paths for new clients. The other 66 paths are deprecated compatibility aliases. Regenerate with PowerShell 7 against the running development service from the repository root.

    ./scripts/export-openapi.ps1 -BaseUrl http://127.0.0.1:8080/api

Use the [authentication contract](AUTHENTICATION.md) for token rotation and logout. Send the access token as Authorization: Bearer <accessToken>. Refresh once per session at a time and atomically replace both tokens. Omit the access header on refresh. Read data from successful JSON responses and handle 204 separately. Use the [error contract](ERROR_CONTRACT.md) for field violations and request IDs. A 403 requires the correct account role.

## Product media

An administrator sends POST /api/v1/product/admin/img/{id} with the product ID and one multipart/form-data field named image. Let the HTTP client set the boundary. The service reads JPEG or PNG content up to 5 MiB and 4096 pixels on each axis. Read the updated product from data. Handle 413 for excess size and 502 for provider failures. Delete with DELETE /api/v1/product/admin/img/{id}/{imgId}.

    curl --fail-with-body -H "Authorization: Bearer $ADMIN_TOKEN" -F "image=@product.png" http://127.0.0.1:8080/api/v1/product/admin/img/1

## Repeatable integration check

Follow the [operations guide](../deployment/OPERATIONS_GUIDE.md) on a disposable development database with seeds enabled. Provide distinct ECOMMERCE_SEED_ADMIN_PASSWORD and ECOMMERCE_SEED_CUSTOMER_PASSWORD values. The fixtures use demo.admin@example.test and demo.customer@example.test. Existing accounts retain their passwords.

    ./scripts/smoke-backend.ps1

The customer signs in, rotates credentials, checks the demo book, updates the cart and repeats checkout with one idempotency key. The administrator processes and ships the order, records cash collection and delivers it. The customer checks history and marks the notification read. The administrator confirms the cash refund and checks restored inventory. Both sessions log out. Each run creates order history.

FE-01, priority P2, depends on phases 1–7. The packaged Java 21 service exported 132 paths and the repeat journey passed against MySQL 8.4.13. The prior suite verified seed idempotency and schema guards. Live media and mail delivery require external credentials.
