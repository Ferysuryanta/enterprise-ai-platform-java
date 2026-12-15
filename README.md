# Enterprise AI Platform (Java)

An enterprise AI platform built as **microservices** with Java 21, Spring Boot 4.2 and Spring AI 2.1:
question answering over internal documents (RAG), an assistant that can take actions (tool calling),
and an MCP server that connects company data to AI clients.

The focus is not another chatbot demo but quality that is **measured** (automated evaluation),
**secure** (authorisation enforced in code, not in prompts) and **production-ready** (observability, CI/CD, IaC).

## Architecture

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
    ingest --> aigw
    aigw --> llm[AI models: Ollama / cloud]
```

- **Synchronous (REST)** for question answering; **asynchronous (Kafka)** for document ingestion.
- **Every AI model call** goes through `ai-gateway-service`: routing, fallback, caching, quotas, cost tracking.
- **One database per service**, reached only through APIs or events.

Details and the reasoning behind each decision: [`docs/architecture.md`](docs/architecture.md) and [`docs/adr/`](docs/adr/).

## Services

| Service | Responsibility | Status |
| --- | --- | --- |
| [`knowledge-service`](services/knowledge-service/) | Hybrid search (pgvector + PostgreSQL full-text, RRF), file and page citations, Hit@k/MRR evaluation | Active |
| [`ai-gateway-service`](services/ai-gateway-service/) | Every LLM call through an OpenAI-compatible API: model routing, fallback, metrics | Active |
| `ingest-worker` | PDF extraction, chunking and embedding, asynchronously (Kafka) | Planned |
| `api-gateway` | Single entry point: token validation (Keycloak), rate limiting | Planned |
| `assistant-service` | Conversations, tool calling with confirmation, sessions | Planned |
| `order-service` | Sample business system (orders, products, tickets) for tool calling | Planned |
| `mcp-server` | Stateless MCP server for external AI clients | Planned |

## Repository layout

```
enterprise-ai-platform-java/
├── pom.xml                  Maven parent: Spring Boot / Spring AI versions for every service
├── services/                one folder per service (Spring Boot)
│   ├── knowledge-service/
│   └── ai-gateway-service/
├── libs/                    shared technical libraries (no shared entities or DTOs)
├── infra/
│   ├── docker-compose/      local development environment
│   ├── k8s/                 Kubernetes manifests / Helm (later phase)
│   └── terraform/           cloud infrastructure (later phase)
└── docs/
    ├── architecture.md
    └── adr/                 Architecture Decision Records
```

## Quick start

Prerequisites: Docker, Java 21, Maven and [Ollama](https://ollama.com) on your machine.

```bash
ollama pull nomic-embed-text
ollama pull llama3.2

# knowledge-service database
docker compose -f infra/docker-compose/docker-compose.yml up -d

# build and test every service
mvn verify

# run the gateway (port 8081), then knowledge-service (port 8080) in a second terminal
(cd services/ai-gateway-service && mvn spring-boot:run)
(cd services/knowledge-service && mvn spring-boot:run)
```

Open http://localhost:8080. The full guide is in [`services/knowledge-service/README.md`](services/knowledge-service/README.md).

## Roadmap

1. [x] knowledge-service: RAG + hybrid search + evaluation
2. [x] Multi-module monorepo layout for microservices
3. [x] Extract `ai-gateway-service` (caching and quotas still to come)
4. [ ] `ingest-worker` + Kafka
5. [ ] `api-gateway` + Keycloak, then `assistant-service` + `order-service`
6. [ ] `mcp-server`
7. [ ] Kubernetes (Helm), OpenTelemetry, Grafana, Terraform

## Stack

Java 21 · Spring Boot 4.2 · Spring AI 2.1 · PostgreSQL + pgvector · Kafka · Keycloak · Ollama · Docker · Maven
