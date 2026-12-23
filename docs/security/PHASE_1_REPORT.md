# Phase 1 completion report — security and authentication

## Objective

Establish a secure authentication lifecycle and enforce access boundaries while preserving the existing repository and ecommerce implementation.

## Completed implementation

- Replaced the committed JWT signing key with external random key configuration; accesses carry user/session identifiers and are limited to 15 minutes by default.
- Added database-backed authentication, hashed refresh credentials, rotation, replay-family revocation, logout and expired-session cleanup.
- Added validated BCrypt registration/login, purpose-specific one-time verification and recovery challenges, resend, password reset and all-session revocation.
- Implemented rate limiting, neutral authentication errors, strict role/method policies, owner checks, stateless security, restricted CORS and security headers.
- Removed the credential-logging controller aspect and unsafe shared authentication DTO; introduced validated requests and safe profile response. Prevented payment entity user exposure; documented auth contracts in generated OpenAPI.
- Moved the existing ignored local configuration outside packaged resources, rotated the local key and disabled protocol/SQL debugging. Set local schema handling to validate to prevent automatic changes to existing databases. Added an environment-backed sample configuration and packaging exclusions.
- Updated Spring Boot to 3.5.16, patched selected managed dependencies and removed the unused dynamic TestNG dependency.

## Confirmed defects addressed

SEC-01 through SEC-10 and the newly discovered SEC-12 build resource exposure have corresponding implementation and verification updates in ISSUE_REGISTER.md. DEP-01 was reviewed and remediated for the current component baseline; DEP-03 remains a framework-lifecycle requirement. General response architecture, payment business lifecycle, inventory and order totals are scheduled separately.

## Engineering decisions

Database-backed session identity enables revocation at the next request. The per-user lock provides a shared serialization boundary for token mutations and challenge consumption; explicit locking reads avoid stale MySQL snapshots. Opaque refresh/account tokens are stored as SHA-256 hashes. Mail is dispatched after commit through a bounded executor; durable notifications and shared abuse limits require later infrastructure justification. See ADR-002 and SECURITY_MODEL.md.

The original Java/Spring major versions are preserved. The final OSS Boot 3.5 patch and selected dependency overrides were chosen after advisory and compatibility review. A supported major-release evaluation is recorded for Phase 2.

## Files

Security implementation spans Security, Util, Config, Controller, Service/User, account mail/verification service, relevant models/repositories and the order owner checks. Removed the original ControllerAspect and UserDTO; added the new auth requests, token/session service, limiter, profile DTO, error handling and mail configuration. POM, ignore rules and external configuration template were updated. New documentation covers auth contracts, security model, ADR, deployment configuration, test results, dependency review and project status. Existing user changes in PaymentController and PaymentServiceImpl were retained; the prior ControllerAspect changes were whitespace around the removed logging implementation.

## Verification

| Acceptance | Result |
|---|---|
| Code and local signing key externalized | Verified; old signatures rejected in test, zero configuration files inside final JAR |
| Access token validation and consistent authentication errors | Verified by JWT/filter and API tests |
| Rotation, revocation, expiry and logout | Verified on real MySQL, including concurrent refresh |
| Registration, verification/recovery | Verified on real MySQL, including concurrent registration and verification, recovery, challenge expiry and one-time use |
| Protected profile, payment and order access | Verified representative cross-customer and administrator requests, JSON redaction and disabled-user access |
| Account rate limits and browser controls | Verified by limiter/API tests, allowed/disallowed origins and security headers |
| Credential logging regression | Verified during end-to-end auth lifecycle using test output capture |
| Dependency compatibility and vulnerability review | Build/test verified; OSV scanned 130 Maven coordinates and returned three remaining matches assessed as feature-specific |
| Legacy database and production deployment | Pending reviewed migration and external provider/environment verification; no existing database was accessed |

Final Maven verify: BUILD SUCCESS; 18 tests executed, zero failures/errors/skips, including seven MySQL integration tests. One context test existed before Phase 1; 17 regression tests were added. Details and reproduction instructions are in docs/testing/TEST_REPORT.md.

Phase 0 OSV scan reported 84 component/advisory matches across 20 components. Final Phase 1 scan reported three matches across two Spring Framework components after version changes. The application does not use their affected rendering/streaming facilities based on source inspection; the framework line is nevertheless beyond OSS support and must be reevaluated before public deployment.

## Remaining limitations and next phase

No existing database was migrated. Legacy credential-column disposal and duplicate-email reconciliation require a reviewed database migration. Deployment signing keys and external SMTP delivery have not been exercised. Rate limiting and delivery are single-instance features; comprehensive route and business invariant tests, measured coverage and load tests remain pending. The seven MySQL tests ran on a temporary isolated local instance; Docker is still unavailable.

Phase 1 implementation and verification are delivered for owner review. Next recommended phase is Phase 2 architecture and API quality, including supported Spring release evaluation, consistent contracts, removal of remaining dead code, and bounded pagination. Stop at the approval gate before beginning Phase 2.
