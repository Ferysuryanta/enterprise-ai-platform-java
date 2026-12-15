# ai-gateway-service

Part of the [Enterprise AI Platform](../../README.md). Every AI model call in the platform goes through this
service. It speaks a subset of the **OpenAI API**, so any OpenAI client (including Spring AI's OpenAI starter)
can use it by changing only its base URL. Why this design: [ADR-0005](../../docs/adr/0005-ai-gateway-openai-compatible.md).

```
knowledge-service --(OpenAI API)--> ai-gateway-service --> Ollama (today) / cloud providers (later)
                                     routing · fallback · metrics
```

## Endpoints

| Method and path | Purpose |
| --- | --- |
| `POST /v1/chat/completions` | Chat completion (non-streaming). Routed by `model`, with fallback. |
| `POST /v1/embeddings` | Embeddings for a string or a list of strings (`float` or `base64` encoding). |
| `GET /actuator/metrics` | Metrics: `gateway.requests`, `gateway.tokens`, `gateway.fallbacks`. |

Bare paths (`/chat/completions`, `/embeddings`) work too. Errors use the OpenAI error shape
`{"error": {"message": ..., "type": ...}}`.

## Routing and fallback

```yaml
gateway:
  chat:
    default-model: llama3.2
    routes:
      "[llama3.2]":      # the model name clients ask for
        - llama3.2       # primary upstream model
        - qwen2.5        # fallback, tried only if the primary fails
  embedding:
    model: nomic-embed-text
```

Embeddings have no fallback on purpose: vectors from a different model would not match the vectors already stored.

## Running

Ollama must be running on your machine with the models pulled (`ollama pull llama3.2`, `ollama pull nomic-embed-text`).

```bash
cd services/ai-gateway-service
mvn spring-boot:run
```

The gateway listens on port **8081**. Try it:

```bash
curl http://localhost:8081/v1/chat/completions \
  -H "Authorization: Bearer local-dev-key" \
  -H "Content-Type: application/json" \
  -d '{"model": "llama3.2", "messages": [{"role": "user", "content": "Say hello in one word"}]}'

curl http://localhost:8081/v1/embeddings \
  -H "Authorization: Bearer local-dev-key" \
  -H "Content-Type: application/json" \
  -d '{"model": "nomic-embed-text", "input": "annual leave"}'

curl http://localhost:8081/actuator/metrics/gateway.tokens
```

## Configuration

| Property / env | Default | Notes |
| --- | --- | --- |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Upstream Ollama server. |
| `AI_GATEWAY_API_KEY` | `local-dev-key` | Bearer key clients must send. Empty disables the check (local use only). |
| `gateway.chat.default-model` | `llama3.2` | Used when a request names no model. |
| `gateway.chat.routes` | `llama3.2 → [llama3.2]` | Requested model → upstream models in order. |
| `EMBEDDING_MODEL` | `nomic-embed-text` | The only embedding model served. |

## Not yet

- Streaming responses (`"stream": true`)
- Cloud providers (Claude, OpenAI, Gemini) as routes
- Semantic caching and per-client quotas
- Resilience4j circuit breaker (today: timeout + fallback on error)
