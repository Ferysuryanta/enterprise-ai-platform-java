# ADR-0001: Incremental microservices with the strangler pattern

**Status:** Accepted

## Context

The platform started as a single RAG application. Next on the roadmap are tool calling, an MCP server,
an AI gateway and asynchronous ingestion, which have different scaling needs and release cycles.

## Decision

The platform evolves into microservices **incrementally**. A service is extracted only when there is a
clear technical reason (a different load profile, a different release cycle, or a policy that must be
centralised). The order is: ai-gateway-service, ingest-worker + Kafka, api-gateway + Keycloak,
assistant-service + order-service, mcp-server, then Kubernetes.

## Alternatives

- **Stay a modular monolith:** simplest, but it does not demonstrate the distributed patterns
  (events, gateways, resilience between services) this portfolio aims to show.
- **Split every service at once:** high risk; many new pieces (Kafka, gateway, tracing) would have to
  work together before anything runs.

## Consequences

- Every extraction is recorded in a new ADR with its reasons and impact.
- Latency between services must be measured (p95) before and after each extraction.
- OpenTelemetry is mandatory from the second service onwards.
