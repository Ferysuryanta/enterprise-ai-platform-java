# Enterprise AI Platform (Java)

Platform AI untuk perusahaan yang dibangun bertahap dengan Java 21, Spring Boot 4.2, dan Spring AI 2.1:
tanya jawab dokumen internal (RAG), asisten yang bisa menjalankan aksi (tool calling),
dan MCP server untuk menghubungkan data perusahaan ke klien AI.

Fokusnya bukan sekadar demo chatbot, melainkan kualitas yang **terukur** (evaluasi otomatis),
**aman** (otorisasi di kode, bukan di prompt), dan **siap produksi** (observability, CI/CD, IaC).

## Modul

| Modul | Deskripsi | Status |
| --- | --- | --- |
| [`rag-chat-starter`](rag-chat-starter/) | Chatbot dokumen internal: hybrid search (pgvector + full-text PostgreSQL, RRF), sitasi file dan halaman, evaluasi Hit@k/MRR | Aktif dikembangkan |
| `assistant` | Asisten dengan tool calling, konfirmasi sebelum aksi, session memory | Direncanakan |
| `mcp-server` | MCP server stateless untuk klien AI eksternal | Direncanakan |

## Sorotan teknis

- **Hybrid search:** pencarian vektor dan full-text digabung dengan Reciprocal Rank Fusion,
  sehingga pertanyaan bersinonim dan kode persis (mis. `FRM-HR-01`) sama-sama ditemukan.
- **Evaluasi terukur:** 31 pertanyaan uji dengan jawaban dan halaman sumber yang diharapkan;
  membandingkan mode VECTOR, KEYWORD, dan HYBRID.
- **Model lokal:** berjalan dengan Ollama tanpa API key berbayar; bisa diganti ke provider cloud.

## Roadmap

- [ ] **Fase 1 – Fondasi:** RAG + hybrid search + reranking, tool calling, MCP server, CI, observability, deploy
- [ ] **Fase 2 – Agent dan platform:** agent multi-langkah, AI gateway (routing, fallback, cache), guardrails, LLM-as-a-judge
- [ ] **Fase 3 – Enterprise:** multi-tenant, model self-hosted, multimodal, Kubernetes

## Mulai cepat

Lihat panduan lengkap di [`rag-chat-starter/README.md`](rag-chat-starter/README.md).

```bash
ollama pull nomic-embed-text && ollama pull llama3.2
cd rag-chat-starter
docker compose up -d
mvn spring-boot:run
```

Buka http://localhost:8080.

## Stack

Java 21 · Spring Boot 4.2 · Spring AI 2.1 · PostgreSQL + pgvector · Ollama · Docker · Maven
