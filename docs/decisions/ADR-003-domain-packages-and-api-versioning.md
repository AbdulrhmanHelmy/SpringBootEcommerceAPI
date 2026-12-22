# ADR-003: Domain packages and versioned API contracts

Status: accepted in Phase 2.

## Context

The original technical-layer packages encouraged controller-to-repository coupling, entity serialization, inconsistent response contracts, and cross-domain dependencies that were difficult to review. There is no deployed frontend contract yet.

## Decision

Organize the application into vertical domain packages and shared infrastructure, keeping a single deployment and database. Controllers use validated immutable request records and typed response records. Application services map entities to responses inside transactions, allowing open-in-view to be disabled. Cross-domain persistence relationships are retained until the database phase. Keep repository access in the owning package, except authentication's user-lock coordination.

The canonical HTTP namespace is /v1 beneath the configured servlet context. Retain existing unversioned routes as deprecated aliases to the same current contract, with identical method-specific authorization and rate limiting. The aliases ease development migration; their previous payload shapes and success statuses are not frozen. Versioned collection endpoints return explicit page metadata and stable ID ordering. Creation uses HTTP 201 and Location, deletion/cancellation/cleanup use HTTP 204, and validation/conflicts/authentication use the documented error envelope.

## Alternatives and consequences

A new project or microservices would lose the original development context and introduce unnecessary distributed communication. Keeping entity serialization would reduce mapping code but couple the API to persistence changes and expose unintended fields. A fully independent module model with separate persistence schemas would be premature before the database audit and core workflows.

The package move changes Java import paths and API clients must adapt to the documented payload changes. Architecture tests enforce the immediate boundaries; domain-specific persistence interfaces, query tuning and migration safety remain later work.
