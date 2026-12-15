# Arsitektur Enterprise AI Platform

Platform terdiri dari tujuh service Spring Boot di satu monorepo. Service dipecah bertahap dari
aplikasi RAG yang sudah ada (strangler pattern), satu service setiap kali ada alasan teknis yang jelas.

## Peta service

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
    ingest -- DocumentIndexed --> kafka
    ingest --> aigw
    aigw --> llm[Model AI: Ollama / cloud]
```

| Service | Tanggung jawab | Data miliknya | Alasan dipisah |
| --- | --- | --- | --- |
| `api-gateway` | Routing, validasi token, rate limit | – | Satu pintu masuk; keamanan di satu tempat |
| `knowledge-service` | Hybrid search, sitasi, manajemen dokumen | PostgreSQL + pgvector | Inti RAG, dipakai banyak service |
| `ingest-worker` | Ekstrak PDF, chunking, embedding (async) | Object storage (MinIO/S3) | Beban berat; di-scale terpisah dari pencarian |
| `assistant-service` | Percakapan, tool calling, konfirmasi aksi, session | PostgreSQL + Redis | Logika percakapan paling sering berubah |
| `ai-gateway-service` | Semua panggilan LLM: routing, fallback, cache, kuota, biaya | Redis | Kebijakan model dan kontrol biaya terpusat |
| `mcp-server` | Tool dan data untuk klien AI eksternal (stateless) | – | Antarmuka publik dengan siklus rilis sendiri |
| `order-service` | Sistem bisnis contoh (pesanan, produk, tiket) | PostgreSQL | Simulasi sistem perusahaan yang dipanggil tool |

## Komunikasi

- **Sinkron (REST, nanti bisa gRPC)** untuk jalur tanya jawab, karena pengguna menunggu jawaban.
- **Asinkron (Kafka)** untuk ingest: `DocumentUploaded` → `ingest-worker` → `DocumentIndexed`.
- **Ketahanan:** Resilience4j (timeout, retry, circuit breaker) di setiap panggilan antar service.
- **Kontrak:** OpenAPI per service dan contract test; tidak ada entity atau DTO bersama.

## Data

Setiap service memiliki database sendiri. Service lain tidak boleh membaca tabel milik service lain
secara langsung; data diakses lewat API atau event.

## Observability

OpenTelemetry dipasang sejak service kedua, sehingga satu permintaan bisa diikuti dari api-gateway
sampai panggilan model AI. Metrik token, biaya, dan latensi p95 ditampilkan di Grafana.

## Urutan migrasi

1. Rapikan batas modul di aplikasi yang ada (verifikasi dengan Spring Modulith).
2. Maven multi-module: `rag-chat-starter` → `services/knowledge-service`. **(selesai)**
3. Pisahkan `ai-gateway-service`.
4. `ingest-worker` + Kafka.
5. `api-gateway` + Keycloak, lalu `assistant-service` + `order-service`.
6. `mcp-server`.
7. Kubernetes (Helm), OpenTelemetry, Grafana, Terraform.

## Risiko yang dipantau

- **Latensi:** setiap lompatan antar service menambah waktu tunggu; ukur p95 sebelum dan sesudah pemisahan.
- **RAM untuk dev lokal:** gunakan profile Docker Compose agar hanya service yang dikerjakan yang berjalan.
- **Monolit terdistribusi:** dihindari dengan larangan library entity/DTO bersama dan satu database per service.
