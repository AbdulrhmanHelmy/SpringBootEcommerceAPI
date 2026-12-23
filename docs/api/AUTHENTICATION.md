# Authentication API

Canonical paths use /v1 relative to the configured servlet context (the existing local configuration uses /api, so /api/v1/auth/login is the canonical login URL). For clarity, the table below omits /v1. Legacy unversioned aliases remain deprecated and share the current contract and security policy. Use JSON requests and HTTPS. Public authentication operations do not require the access token; omit the Authorization header when refreshing. Responses with a token pair use Cache-Control: no-store.

| Method | Path | Request | Success |
|---|---|---|---|
| POST | /auth/register | email, password, username | 202 neutral acknowledgement |
| POST | /auth/login | email, password | 200 token pair |
| POST | /auth/verify | token | 200 account verified |
| POST | /auth/verification/resend | email | 202 neutral acknowledgement |
| POST | /auth/password/forgot | email | 202 neutral acknowledgement |
| POST | /auth/password/reset | token, password | 200 password reset |
| POST | /auth/refresh | token (refresh token) | 200 replacement pair |
| POST | /auth/logout | Authorization bearer access JWT | 204 |
| GET | /user | Authorization bearer access JWT | 200 current profile |
| DELETE | /admin/verification/tokens/expired | ADMIN bearer | 204 |
| DELETE | /admin/sessions/expired | ADMIN bearer | 204 |

The existing login response now returns an object under data. Example structure (placeholder values):

```json
{
  "message": "Authenticated",
  "data": {
    "accessToken": "<signed access JWT>",
    "refreshToken": "<opaque refresh token>",
    "expiresIn": 900,
    "tokenType": "Bearer"
  }
}
```

Send `Authorization: Bearer <accessToken>` for protected requests. Refresh submits the current refresh token in the JSON body. Store and replace both returned credentials together; avoid concurrent refresh calls. Once a family expires or is revoked, log in again.

Account email contains a one-time token; a configured account HTTPS URL may carry it in a fragment for future frontend handling. Submit that token to the appropriate POST endpoint. The former GET /auth/verify and GET /admin/deleteTokens routes were replaced with explicit state-changing methods to keep tokens out of URL queries and avoid mutating GET operations.

The profile response includes id, email, username, role, balance, and verified. Passwords and security implementation details are never returned.

| HTTP | Meaning |
|---|---|
| 400 | Invalid request, expired or consumed account challenge |
| 401 | Missing, expired, invalid or revoked authentication |
| 403 | Insufficient role or cross-account resource access |
| 404 | Resource unavailable |
| 409 | Database integrity conflict |
| 429 | Rate limit exceeded; honor Retry-After |
| 500 | Unexpected failure with neutral error message |
| 503 | Authentication session database unavailable |

The Phase 2 error envelope adds code, requestId and validation violations alongside message and data (null). See [error contract](ERROR_CONTRACT.md) and [versioned API reference](API_REFERENCE.md).
