# ADR-005: Versioned schema and transactional integrity

Status: accepted.

The earlier schema evolved through Hibernate updates and represented money with floating point. Existing records must survive migration and checkout must preserve monetary and stock invariants.

Use Flyway with an explicit legacy schema baseline followed by a preflight-validated upgrade. Existing schema baselining is an operator-controlled operation. Hibernate validates the resulting schema. Prefer restrictive references, uniqueness and check constraints over reliance on service validation alone. Store decimal amounts and snapshots on orders. Use aggregate versions and deterministic pessimistic locking for stock and coupon allocation within local transactions.

The schema upgrade requires a backup and rehearsal because MySQL DDL is nontransactional. Legacy snapshots can reconstruct only currently available information. Concurrent checkout transactions may contend for product or coupon rows; deterministic lock ordering limits deadlock risk. No additional infrastructure is needed for these invariants.
