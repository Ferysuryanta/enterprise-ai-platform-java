# Enterprise AI Platform (Java)

Platform AI untuk perusahaan, dibangun sebagai **microservices** dengan Java 21, Spring Boot 4.2, dan Spring AI 2.1:
tanya jawab dokumen internal (RAG), asisten yang bisa menjalankan aksi (tool calling),
dan MCP server untuk menghubungkan data perusahaan ke klien AI.

Fokusnya bukan sekadar demo chatbot, melainkan kualitas yang **terukur** (evaluasi otomatis),
**aman** (otorisasi di kode, bukan di prompt), dan **siap produksi** (observability, CI/CD, IaC).

## Arsitektur

```mermaid
flowchart LR
    web[Aplikasi web] --> gw[api-gateway]
    mcpc[Klien MCP eksternal] --> gw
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
    aigw --> llm[Model AI: Ollama / cloud]
```

- **Sinkron (REST)** untuk jalur tanya jawab; **asinkron (Kafka)** untuk ingest dokumen.
- **Semua panggilan model AI** lewat `ai-gateway-service`: routing, fallback, cache, kuota, catatan biaya.
- **Satu database per service**, diakses hanya lewat API atau event.

Detail dan alasan setiap keputusan: [`docs/architecture.md`](docs/architecture.md) dan [`docs/adr/`](docs/adr/).

## Services

| Service | Tanggung jawab | Status |
| --- | --- | --- |
| [`knowledge-service`](services/knowledge-service/) | Hybrid search (pgvector + full-text PostgreSQL, RRF), sitasi file dan halaman, evaluasi Hit@k/MRR | Aktif |
| `ai-gateway-service` | Semua panggilan LLM: routing model, fallback, cache, kuota | Berikutnya |
| `ingest-worker` | Ekstrak PDF, chunking, embedding secara asinkron (Kafka) | Direncanakan |
| `api-gateway` | Pintu masuk tunggal: autentikasi token (Keycloak), rate limit | Direncanakan |
| `assistant-service` | Percakapan, tool calling dengan konfirmasi, session | Direncanakan |
| `order-service` | Sistem bisnis contoh (pesanan, produk, tiket) untuk tool calling | Direncanakan |
| `mcp-server` | MCP server stateless untuk klien AI eksternal | Direncanakan |

## Struktur repo

```
enterprise-ai-platform-java/
├── pom.xml                  parent Maven: versi Spring Boot / Spring AI untuk semua service
├── services/                satu folder per service (Spring Boot)
│   └── knowledge-service/
├── libs/                    library teknis bersama (bukan entity/DTO bersama)
├── infra/
│   ├── docker-compose/      lingkungan development lokal
│   ├── k8s/                 manifest Kubernetes / Helm (fase berikutnya)
│   └── terraform/           infrastruktur cloud (fase berikutnya)
└── docs/
    ├── architecture.md
    └── adr/                 Architecture Decision Records
```

## Mulai cepat

Prasyarat: Docker, Java 21, Maven, dan [Ollama](https://ollama.com) di laptop.

```bash
ollama pull nomic-embed-text
ollama pull llama3.2

# database knowledge-service
docker compose -f infra/docker-compose/docker-compose.yml up -d

# build dan test semua service
mvn verify

# jalankan knowledge-service
cd services/knowledge-service
mvn spring-boot:run
```

Buka http://localhost:8080. Panduan lengkap ada di [`services/knowledge-service/README.md`](services/knowledge-service/README.md).

## Roadmap

1. [x] knowledge-service: RAG + hybrid search + evaluasi
2. [x] Struktur monorepo multi-module untuk microservices
3. [ ] Pisahkan `ai-gateway-service`
4. [ ] `ingest-worker` + Kafka
5. [ ] `api-gateway` + Keycloak, lalu `assistant-service` + `order-service`
6. [ ] `mcp-server`
7. [ ] Kubernetes (Helm), OpenTelemetry, Grafana, Terraform

## Stack

Java 21 · Spring Boot 4.2 · Spring AI 2.1 · PostgreSQL + pgvector · Kafka · Keycloak · Ollama · Docker · Maven
