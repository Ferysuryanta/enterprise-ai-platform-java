# ADR-0004: Hybrid search with Reciprocal Rank Fusion

**Status:** Accepted

## Context

Vector search captures meaning and synonyms but often misses exact terms such as form codes and numbers.
PostgreSQL full-text search is the opposite.

## Decision

knowledge-service runs vector search (pgvector) and full-text search (PostgreSQL, `simple` configuration),
then fuses the rankings with Reciprocal Rank Fusion: score = Σ 1 / (60 + rank).

## Alternatives

- **Vector only:** weak on exact terms.
- **Summing normalised scores:** cosine and `ts_rank` scores live on different scales and need weight tuning.
- **A separate vector database:** not needed at the current data size; pgvector keeps relational data and vectors in one place.

## Consequences

- Retrieval modes (`VECTOR`, `KEYWORD`, `HYBRID`) can be compared with the evaluation set in `services/knowledge-service/eval`.
- A reranker (cross-encoder) can be added on top of the hybrid results.
