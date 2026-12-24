# Reliable notification delivery

```mermaid
flowchart LR
    Client --> Domain[Order and payment services]
    Domain --> Transaction[(MySQL domain data and outbox)]
    Transaction --> Worker[Scheduled leased worker]
    Worker --> Inbox[(Customer notification inbox)]
    Worker --> Retry[Retry with backoff]
    Retry --> Worker
    Retry --> Dead[Dead-letter state]
    Dead --> Admin[Administrator retry]
    Admin --> Worker
```

Order creation, fulfillment transitions, cancellation, returns, payment confirmation and refunds create outbox events inside the business transaction. A rolled-back transaction leaves no event or corresponding audit record. Checkout, repeat confirmations and cancellation retain their existing idempotency protections; the database enforces one event for each order and event type.

| Property | Behavior |
|---|---|
| Claim | READ COMMITTED, SELECT FOR UPDATE SKIP LOCKED; random claim token |
| Lease | Two minutes, recoverable after process failure |
| Delivery | Customer inbox insert and delivered status in one transaction |
| Deduplication | Unique outbox event key and unique notification outbox reference |
| Retry | 5, 10, 20 and 40 seconds between attempts; fifth failure is dead-lettered |
| Recovery | Admin retry resets the attempt budget; stale claim tokens are ignored |
| Visibility | Customer-scoped list, unread count and idempotent mark-read; admin outbox inspection |

Jobs are configurable with `ecommerce.jobs.enabled` and the delay settings from `config/application.example.properties`. Unit/context and integration test profiles disable scheduled dispatch to make execution deterministic. In production the scheduler processes bounded batches and reattempts expired leases. Separate periodic tasks remove expired authentication artifacts and drain persistent image deletion retries. No raw tokens, passwords, addresses, provider credentials or exception details appear in the event or audit payloads.

Order and payment notifications are delivered to the authenticated inbox. External gateway or mail notification delivery remains a separately configured integration boundary. The in-app inbox has a transactional exactly-once materialization effect; a remote consumer would require its own idempotency mechanism.
