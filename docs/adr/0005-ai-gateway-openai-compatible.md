# ADR-0005: Extract ai-gateway-service with an OpenAI-compatible API

**Status:** Accepted

## Context

knowledge-service called Ollama directly. Every future service (assistant-service, ingest-worker, mcp-server)
will also need models, and each would otherwise repeat provider settings, timeouts, fallback logic and
cost tracking. Switching provider would mean changing every service.

## Decision

All model calls go through `ai-gateway-service`, which exposes the OpenAI API subset
`POST /v1/chat/completions` and `POST /v1/embeddings`.

- Clients use Spring AI's standard OpenAI starter with `base-url` pointing at the gateway; no custom client code.
- Chat requests are routed by model name to an ordered list of upstream models; the first is primary,
  the rest are fallbacks tried when it fails.
- Embeddings use one fixed model and **never** fall back: vectors from different models are not comparable,
  so a silent switch would corrupt search results.
- Latency, token usage and fallbacks are recorded as Micrometer metrics.
- A shared bearer key protects the gateway in local development; Keycloak replaces it with the api-gateway step.

## Alternatives

- **Custom gateway API:** full freedom, but every client needs a hand-written HTTP client.
- **Ollama-compatible API:** easy for the current setup, but ties the contract to one provider.
- **An off-the-shelf proxy (e.g. LiteLLM):** less code, but the routing and metrics logic is the point of this portfolio piece, and it adds a non-Java runtime.

## Consequences

- Moving to a cloud provider is a gateway configuration change; knowledge-service stays the same.
- One extra network hop per model call; its p95 cost must be measured and recorded.
- Retrieval quality must match the evaluation baseline from before the extraction.
- Streaming responses are not supported yet.
