# knowledge-service: Internal Document Chatbot (RAG)

Part of the [Enterprise AI Platform](../../README.md). This service owns its own PostgreSQL + pgvector database.

Upload PDFs (SOPs, HR policies, manuals), then ask questions in everyday language. Answers are built only from the documents and cite the source file and page.

**Stack:** Java 21, Spring Boot 4.2, Spring AI 2.1, PostgreSQL + pgvector, Maven, Docker Compose.
All model calls go through [`ai-gateway-service`](../ai-gateway-service/) over its OpenAI-compatible API, so this service has no provider-specific code.

## RAG flow

```
INGEST : PDF -> read page by page -> split into chunks -> embeddings -> store in pgvector
ASK    : question -> [vector (pgvector) + full-text (PostgreSQL)] -> fuse with RRF -> 5 chunks
         -> LLM + context -> answer + sources
```

## Hybrid search

Vector search captures meaning ("uang saku dinas" ≈ "uang harian", two Indonesian phrasings of a travel allowance),
but often misses exact terms such as the form code `FRM-FIN-07` or numbers. PostgreSQL full-text search is the opposite.
`HybridRetriever` runs both and fuses their rankings with
**Reciprocal Rank Fusion** (score = Σ 1/(60 + rank)), so cosine scores and `ts_rank`
never need to be normalised.

- Full-text uses the `'simple'` configuration (PostgreSQL ships no Indonesian dictionary), with a
  GIN index created automatically at startup (`FullTextIndexInitializer`).
- Questions become an OR query after Indonesian stopwords are removed (`KeywordQuery`);
  only letters and digits pass through, so tsquery syntax cannot be injected.
- The mode is set with `app.rag.retrieval-mode`: `VECTOR`, `KEYWORD`, or `HYBRID` (default).

## Project structure

```
src/main/java/com/example/ragchat/
├── RagChatApplication.java
├── chat/
│   ├── ChatController.java      POST /chat
│   ├── ChatService.java         RAG core: retrieve -> augment -> generate
│   └── ContextBuilder.java      builds the context and the list of sources
├── retrieval/
│   ├── HybridRetriever.java     vector + full-text, fused with RRF
│   ├── KeywordSearch.java       PostgreSQL full-text over the vector_store table
│   ├── KeywordQuery.java        question -> safe tsquery
│   ├── RankFusion.java          Reciprocal Rank Fusion
│   └── FullTextIndexInitializer.java
├── eval/
│   ├── EvalRunner.java          "eval" profile: computes Hit@1, Hit@k, MRR, answer accuracy
│   ├── EvalCase.java
│   └── RetrievalMetrics.java
├── document/
│   ├── DocumentController.java  POST/GET/DELETE /documents
│   ├── IngestService.java       PDF -> chunks -> pgvector pipeline
│   └── DocumentRepository.java  queries the vector_store table
├── config/
│   └── ModelWarmup.java         calls both models once at startup
└── common/
    └── GlobalExceptionHandler.java
src/main/resources/
├── application.yml
└── static/index.html            simple demo UI
```

## Running

### Prerequisites

- Docker (for PostgreSQL + pgvector)
- [Ollama](https://ollama.com) installed directly on your machine (faster than in Docker because it can use the GPU)
- Java 21 and Maven (Option B only)

Pull the models once:

```bash
ollama pull nomic-embed-text   # embeddings, ~270 MB
ollama pull llama3.2           # chat, ~2 GB
```

> **Database port:** the PostgreSQL container is mapped to port **5436** on the host so it does not clash
> with a local PostgreSQL on 5432. Inside the Docker network the service still connects to port 5432.

### Option A: run the services in Docker

From the **repo root**:

```bash
docker compose -f infra/docker-compose/docker-compose.yml --profile app up --build
```

This starts the database, `ai-gateway-service` and `knowledge-service`. The gateway reaches Ollama on the host
through `host.docker.internal:11434`. Open http://localhost:8080.

### Option B: develop in the IDE (recommended while learning)

1. Start only the database, from the **repo root**:
   ```bash
   docker compose -f infra/docker-compose/docker-compose.yml up -d
   ```
2. Start the gateway (`AiGatewayApplication` in IntelliJ, or from `services/ai-gateway-service`):
   ```bash
   mvn spring-boot:run
   ```
3. Run this service from IntelliJ (`RagChatApplication`), or from the `services/knowledge-service` folder:
   ```bash
   mvn spring-boot:run
   ```
4. Open http://localhost:8080.

At startup, `ModelWarmup` calls the embedding and chat models once so the first question
is not slow. Turn it off with `app.rag.warmup=false`.

## Try the API

```bash
# Upload a document
curl -F "file=@sop-hr.pdf" http://localhost:8080/documents

# List documents
curl http://localhost:8080/documents

# Ask a question (the sample documents are in Indonesian; answers follow the question's language)
curl -X POST http://localhost:8080/chat \
  -H "Content-Type: application/json" \
  -d '{"question": "Berapa hari jatah cuti tahunan?"}'

# Delete a document
curl -X DELETE http://localhost:8080/documents/sop-hr.pdf
```

## Key configuration (`application.yml`)

| Property | Default | Notes |
| --- | --- | --- |
| `AI_GATEWAY_URL` (env) | `http://localhost:8081/v1` | Base URL of ai-gateway-service. |
| `AI_GATEWAY_API_KEY` (env) | `local-dev-key` | Bearer key the gateway expects. |
| `CHAT_MODEL` (env) | `llama3.2` | Model name sent to the gateway, which maps it to upstream models. |
| `EMBEDDING_MODEL` (env) | `nomic-embed-text` | Must match the gateway's embedding model. If you change it, update `dimensions`. |
| `spring.ai.vectorstore.pgvector.dimensions` | `768` | Must match the embedding model's dimensions. |
| `app.rag.retrieval-mode` | `HYBRID` | `VECTOR`, `KEYWORD` or `HYBRID`. |
| `app.rag.top-k` | `5` | Chunks retrieved per question. |
| `app.rag.candidates` | `20` | Candidates from each method before fusion. |
| `app.rag.similarity-threshold` | `0.5` | Raise it to be stricter; lower it if answers are often "not found". |

## Switching to a paid provider (Claude/OpenAI/Gemini)

Providers are configured in [`ai-gateway-service`](../ai-gateway-service/), not here: add the provider and a route there,
and this service keeps working unchanged. If the embedding model changes, delete the database volume (`docker compose -f infra/docker-compose/docker-compose.yml down -v` from the repo root), because the vector dimensions differ.

## Evaluation

The `eval/` folder holds 3 fictional policy documents in Indonesian (leave, business travel, IT security; generated by
`eval/make_docs.py`) and 31 everyday-language questions in `eval/questions.csv`, each with the correct file and page
and a keyword that must appear in the answer.

From `services/knowledge-service`, against an empty database:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=eval
# also score the LLM's answers (slower):
mvn spring-boot:run -Dspring-boot.run.profiles=eval -Dspring-boot.run.arguments=--app.eval.generate=true
```

Results are written to `eval/results.md`: Hit@1, Hit@5 and MRR for VECTOR, KEYWORD and HYBRID,
the questions that missed, and (optionally) the share of answers containing the keyword.

### Results

Measured on the 31 questions in `eval/questions.csv`, top-k = 5,
embedding model `nomic-embed-text`, chat model `llama3.2`.

| Mode | Hit@1 | Hit@5 | MRR |
| --- | --- | --- | --- |
| VECTOR | 0.00 | 0.00 | 0.00 |
| KEYWORD | 0.00 | 0.00 | 0.00 |
| HYBRID | 0.00 | 0.00 | 0.00 |

Answer accuracy (keyword present in the answer, HYBRID mode): **0%**

**Findings:**

- (example) Vector search wins on paraphrased questions, e.g. "uang saku dinas" for "uang harian".
- (example) Keyword search wins on exact codes such as `FRM-HR-01`.
- (example) Hybrid combines both and raises Hit@1 from X to Y.

Per-question details are in [`eval/results.md`](eval/results.md).

## Running the tests

```bash
mvn test
```

## Next steps

- [x] Evaluation dataset of 31 questions + runner for Hit@k, MRR and answer accuracy
- [ ] Compare chunk sizes (e.g. 300 vs 800 tokens) and record the results here
- [x] Hybrid search (PostgreSQL full-text + vectors, RRF)
- [ ] Reranking (cross-encoder) on top of the hybrid results
- [ ] Streaming answers (Server-Sent Events)
- [ ] Integration tests with Testcontainers
- [ ] Deploy to Cloud Run / ECS with Terraform + GitHub Actions

## Version notes

This service uses **Spring Boot 4.2.0** and **Spring AI 2.1.0** (released November 2026) with Java 21.

- Spring AI 2.1 is built on Spring Boot 4.2, so upgrade both together.
- To stay on Spring Boot 4.1, use Spring AI 2.0.x (2.0.3 carries the same security fixes).
- In Spring AI 2.x, model properties have no `.options` segment (e.g. `spring.ai.ollama.chat.model`).
- In Spring Boot 4, the Spring MVC starter is named `spring-boot-starter-webmvc`.

If compilation fails after an upgrade, check the [Spring AI upgrade notes](https://docs.spring.io/spring-ai/reference/upgrade-notes.html).
