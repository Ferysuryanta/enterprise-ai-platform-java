# ADR-0003: One database per service

**Status:** Accepted

## Context

If several services read the same tables, a schema change in one can break another,
and services can no longer be released or scaled independently.

## Decision

Each service owns its database. Another service's data is reached only through its API or its events.
For example, `ingest-worker` does not write to knowledge-service's `vector_store` table directly;
it publishes a `DocumentIndexed` event instead.

## Alternatives

- **One shared database:** simpler and easy to join across, but it produces a "distributed monolith".

## Consequences

- Consistency between services is eventual; flows that span services use events.
- Docker Compose runs several database containers; profiles keep RAM usage manageable.
