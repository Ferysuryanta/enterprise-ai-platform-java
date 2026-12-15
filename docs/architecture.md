# Enterprise AI Platform architecture

The platform consists of seven Spring Boot services in one monorepo. Services are extracted step by step
from the existing RAG application (strangler pattern), one at a time, whenever there is a clear technical reason.

## Service map

```mermaid
flowchart LR
    web[Web app] --> gw[api-gateway]
    mcpc[External MCP clients] --> gw
    gw -.-> kc[Keycloak]
    gw --> asst[assistant-service]
    gw --> know[knowledge-service]
    gw --> mcp[mcp-server]
    asst --> know
    asst --> aigw[ai-gateway-service]
    asst --> order[order-service]
    mcp --> know
    mcp --> order
    know -- DocumentUploaded --> kafka[(Kafka)]
    kafka --> ingest[ingest-worker]
    ingest -- DocumentIndexed --> kafka
    ingest --> aigw
    aigw --> llm[AI models: Ollama / cloud]
```

| Service | Responsibility | Data it owns | Why it is separate |
| --- | --- | --- | --- |
| `api-gateway` | Routing, token validation, rate limiting | – | One entry point; security in one place |
| `knowledge-service` | Hybrid search, citations, document management | PostgreSQL + pgvector | The RAG core, used by many services |
| `ingest-worker` | PDF extraction, chunking, embedding (async) | Object storage (MinIO/S3) | Heavy load; scales separately from search |
| `assistant-service` | Conversations, tool calling, action confirmation, sessions | PostgreSQL + Redis | Conversation logic changes most often |
| `ai-gateway-service` | Every LLM call: routing, fallback, caching, quotas, cost | Redis | Central model policy and cost control |
| `mcp-server` | Tools and data for external AI clients (stateless) | – | Public interface with its own release cycle |
| `order-service` | Sample business system (orders, products, tickets) | PostgreSQL | Simulates the company systems that tools call |

## Communication

- **Synchronous (REST, gRPC later)** on the question-answering path, because the user is waiting for an answer.
- **Asynchronous (Kafka)** for ingestion: `DocumentUploaded` → `ingest-worker` → `DocumentIndexed`.
- **Resilience:** Resilience4j (timeout, retry, circuit breaker) on every call between services.
- **Contracts:** an OpenAPI spec per service plus contract tests; no shared entities or DTOs.

## Data

Each service owns its database. No service reads another service's tables directly;
data is reached through APIs or events.

## Observability

OpenTelemetry is added from the second service onwards, so one request can be followed from api-gateway
to the AI model call. Token usage, cost and p95 latency are shown in Grafana.

## Migration order

1. Clean up module boundaries in the existing app (verified with Spring Modulith).
2. Maven multi-module: `rag-chat-starter` → `services/knowledge-service`. **(done)**
3. Extract `ai-gateway-service`. **(done, see ADR-0005)**
4. `ingest-worker` + Kafka.
5. `api-gateway` + Keycloak, then `assistant-service` + `order-service`.
6. `mcp-server`.
7. Kubernetes (Helm), OpenTelemetry, Grafana, Terraform.

## Risks we watch

- **Latency:** every hop between services adds waiting time; measure p95 before and after each extraction.
- **Local RAM:** use Docker Compose profiles so only the services being worked on run.
- **Distributed monolith:** avoided by banning shared entity/DTO libraries and keeping one database per service.
