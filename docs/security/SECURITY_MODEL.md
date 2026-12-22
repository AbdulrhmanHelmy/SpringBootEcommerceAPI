# Security and authentication model

## Trust boundaries and identity

The API accepts access JWTs in the Authorization bearer header. Each JWT identifies one database-backed session and a user ID. The server validates the HMAC, issuer, audience, expiration and required claims, then loads the active session and account role from MySQL. The session must be unrevoked, unexpired, verified and enabled. Access claims do not grant roles independently. Session authentication runs once inside the Spring Security chain. The application does not use cookie-based authentication or HTTP sessions.

The default access lifetime is 900 seconds; refresh families expire after seven days from login. Refresh does not extend that deadline. Refresh and account tokens contain 256 random bits and are stored as SHA-256 hashes. The raw value is delivered only to its bearer through the authenticated response or account email. New hashes have unique indexes. Legacy raw-token columns are no longer mapped.

```mermaid
sequenceDiagram
    participant Client
    participant API
    participant User
    participant Session
    Client->>API: POST login
    API->>User: BCrypt authentication
    API->>User: lock and recheck current credential
    API->>Session: persist refresh hash and family
    API-->>Client: access JWT and refresh token
    Client->>API: bearer JWT
    API->>Session: validate active session and account
    API-->>Client: authorized response
    Client->>API: POST refresh
    API->>User: acquire row lock
    API->>Session: lock prior token and revoke it
    API->>Session: save successor in same family
    API-->>Client: replacement pair
    Client->>API: replay consumed refresh
    API->>Session: revoke remaining family members
    API-->>Client: HTTP 401
```

The user row is locked before session or account-token mutation. Locking reads are used on session/challenge rows so MySQL's typical REPEATABLE READ isolation cannot reuse the earlier scalar lookup snapshot. A replay revokes still-active family members in a transaction committed even though HTTP 401 is returned. Concurrent refresh of a single token intentionally yields one issuance and one replay rejection, which invalidates the successor. Clients must coordinate a single refresh attempt and replace both credentials together. Logout revokes the current family. Password reset revokes all sessions for the account. An already authenticated in-flight request may finish; future authentication checks reject the revoked session.

## Registration and account challenges

Registration uses a normalized email, BCrypt and minimum 12 characters / maximum 72 UTF-8 bytes. Existing shorter passwords remain usable at login. Email, password and name are validated before account creation. The database has a unique email constraint. A registered account begins unverified with USER role. Login responses do not disclose whether an account is absent, disabled, unverified or has invalid credentials.

Verification and password recovery each issue an independently generated token with a 15-minute expiry and explicit purpose. At most one challenge is active per account, so a newly requested challenge replaces the previous one. A verification token cannot reset a password and a reset token cannot verify an account. Redemption and account mutation share a transaction. Email is dispatched asynchronously after the account transaction commits, using a bounded in-process executor. Failure is logged without addresses, credentials or SMTP exception content; requests can be repeated subject to limits. Delivery is not durable across process termination. A transactional outbox is a later capability.

Registration, resend and recovery use a common HTTP 202 response. Concurrent duplicate registration is handled outside the registration transaction: if the account already exists after a uniqueness conflict, the same HTTP 202 acknowledgement is returned. Response timing is not guaranteed identical. Initial rate limits are per source address (30 authentication POST requests per 60-second window) and per normalized account/action (eight login attempts, three registration attempts, three verification-resend attempts and three recovery attempts per 60-second window). State is bounded, in memory and per instance. Deploy behind a trusted proxy with correct address forwarding and external traffic controls before horizontal scaling. No arbitrary client-supplied forwarding header is used by the limiter.

## Authorization

Public operations are explicitly listed by HTTP method; everything else requires its matching role or is denied. Public catalog is GET-only. Catalog administration, coupon administration, all-order administration and token/session cleanup require ADMIN. Cart, favourites, orders, payments and user profile require USER or ADMIN. The order service separately checks ownership for fetch, update, cancel and delete; payment initiation delegates to that check. Cross-account checks for new resources must be implemented at their domain boundary.

CORS defaults to no external origins. Configured origins must be explicit. Credentials are not accepted by CORS. CSRF is disabled for the bearer-only API, and must be reconsidered if cookie-based authentication is introduced. Spring Security's cache-control, HSTS on HTTPS, frame denial and content-type protection are retained; referrer policy is no-referrer. Authenticate over HTTPS outside local development.

The User profile uses a response DTO; entity passwords and payment user association are ignored in JSON. Authentication request diagnostics redact secrets. The old controller argument/result logging aspect has been removed. Central exception handling produces neutral client messages and records only the exception type for unexpected controller failures. The remaining non-authentication entity/DTO architecture and structured operational logging are addressed in Phase 2.

## Threats and residual constraints

| Threat | Mitigation | Residual limitation |
|---|---|---|
| Forged access token | External random signing key, issuer/audience and active session validation | Symmetric key requires protected deployment configuration and coordinated rotation |
| Stolen refresh token | Hashed persistence, one-time rotation and family revocation on replay | A bearer token can be used before detection; client storage and TLS matter |
| Credential brute force | BCrypt, IP and account limits, neutral responses | In-memory limits reset on restart and are not shared across instances |
| Account token guessing/replay | 256-bit random purpose-bound expiring tokens and user-locked redemption | Email account security and actual SMTP delivery remain external |
| Cross-customer resource access | Database role, owner/admin checks, explicit route policy | Future resources require independent authorization tests |
| Sensitive logging | DTO redaction, no argument logging, neutral errors, mail debug disabled | Operational proxy and external service log policies must be checked separately |
| Legacy data | Old access signatures fail and legacy raw token fields cannot authenticate | Existing database upgrade and historical credential disposal require reviewed migration |

## Phase 2 update

Canonical API routes now use /v1 beneath the servlet context, with unversioned deprecated aliases governed by the same security rules and account/IP limits. Shared error responses include request correlation and safe validation details. The application uses typed response records and operates with open-in-view disabled. See [API reference](../api/API_REFERENCE.md) and [error contract](../api/ERROR_CONTRACT.md).
