# ADR-002: Database-backed access and rotating refresh credentials

Status: accepted for Phase 1.

## Context

The previous implementation generated 24-hour signed access credentials, stored bearer values in Session, and did not consult that state for requests. Logout, rotation, account disabling and password recovery require immediate revocation. The platform already depends on MySQL and currently runs as one application deployment.

## Decision

Use signed access JWTs with a 15-minute default lifetime and user/session identifiers. Resolve the corresponding active session and current user on protected requests. Store one-way hashes of random refresh credentials, retaining consumed rows until family expiry to detect replay. Serialize session and account-challenge mutations through the user row and locking reads. Use a fixed seven-day default family lifetime and revoke the entire family on refresh reuse or logout, and all user sessions on password reset.

## Alternatives

- Stateless short-lived JWTs reduce per-request database queries but do not provide immediate revocation.
- Redis-backed revocation and distributed throttling can reduce database traffic and share rate state across replicas, but would require additional infrastructure and reliability semantics. These are candidates if measurement or a multi-instance deployment requires them.
- An external identity provider may reduce custom credential lifecycle maintenance, but changes the system architecture and needs separate evaluation.

## Consequences

The session query introduces a database dependency on authenticated requests and a user-row lock on mutations. This gives a simple, verifiable transaction boundary. Token refresh requires client-side coordination; intentional replay invalidates the successor. Cleanup removes expired rows; active replay history is preserved. Database performance, distributed request limits and durable notification delivery will be addressed in later phases.
