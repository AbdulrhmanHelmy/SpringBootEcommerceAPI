# Phase 5 report — Advanced backend engineering

The commerce monolith now persists order and payment events in the same transaction as the domain mutations. A scheduled worker leases due events, delivers them into a per-customer inbox, retries failures with exponential backoff, recovers expired leases and retains dead-letter events for administrator replay. The event key and inbox outbox-reference constraint preserve delivery idempotency. Customer endpoints include notification listing, unread counts and mark-read operations.

The audit domain records business and successful account actions with actor/resource identifiers and UTC timestamps. Reporting exposes bounded administrator-only order counts, payment settlements and refunds separated by date, currency and method, and historical product line-value rankings. V4 preserves existing database rows and reconstructs legacy payment timestamps from available data. Authentication and image cleanup have configurable background jobs alongside the notification dispatch job.

The [notification architecture](../architecture/NOTIFICATION_DELIVERY.md), [reporting and audit design](../architecture/REPORTING_AND_AUDIT.md), [infrastructure ADR](../decisions/ADR-006-outbox-and-infrastructure.md) and [test report](../testing/PHASE_5_TEST_REPORT.md) document implementation, boundaries and verification. Redis caching and RabbitMQ remain deferred because bounded catalog queries and a transactional database inbox solve the current measured requirements. External provider integration remains separately configured; no real payment or email credentials were used for tests.

Maven clean verify passed 44 tests with zero failures or errors, including 27 real-MySQL tests. Four Docker-specific scenarios were skipped while their local equivalents passed. OSV found zero affected components among 171 resolved JAR coordinates. A separate packaged-application smoke test confirmed the actual scheduled worker delivered a pending event in one attempt with one customer inbox record.

The original application database requires its reviewed backup and migration procedure. Phase 6 is the next approval gate. Four phases remain in the roadmap.
