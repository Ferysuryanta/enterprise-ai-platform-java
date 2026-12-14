# RAG Chat: Chatbot Dokumen Internal

Unggah PDF (SOP, kebijakan HR, manual), lalu tanya dalam bahasa sehari-hari. Jawaban disusun hanya dari isi dokumen dan menyebutkan file serta halaman sumbernya.

**Stack:** Java 21, Spring Boot 4.2, Spring AI 2.1, PostgreSQL + pgvector, Ollama (model lokal gratis), Maven, Docker Compose.

## Alur RAG

```
INGEST   : PDF -> baca per halaman -> pecah jadi chunk -> embedding -> simpan di pgvector
TANYA    : pertanyaan -> embedding -> cari 5 chunk paling mirip -> LLM + konteks -> jawaban + sumber
```

## Struktur proyek

```
src/main/java/com/example/ragchat/
├── RagChatApplication.java
├── chat/
│   ├── ChatController.java      POST /chat
│   ├── ChatService.java         inti RAG: retrieve -> augment -> generate
│   └── ContextBuilder.java      menyusun konteks + daftar sumber
├── document/
│   ├── DocumentController.java  POST/GET/DELETE /documents
│   ├── IngestService.java       pipeline PDF -> chunk -> pgvector
│   └── DocumentRepository.java  query tabel vector_store
└── common/
    └── GlobalExceptionHandler.java
src/main/resources/
├── application.yml
└── static/index.html            UI sederhana untuk demo
```

## Cara menjalankan

### Pilihan A: semua di Docker (tidak perlu install Java/Maven)

```bash
docker compose --profile app up --build
```

Buka http://localhost:8080. Saat pertama jalan, model `llama3.2` (~2 GB) dan `nomic-embed-text` (~270 MB) diunduh otomatis, jadi tunggu beberapa menit.

### Pilihan B: development di IDE (disarankan untuk belajar)

1. Jalankan database dan Ollama saja:
   ```bash
   docker compose up -d
   ```
2. Jalankan aplikasi dari IntelliJ (class `RagChatApplication`), atau:
   ```bash
   mvn spring-boot:run
   ```
3. Buka http://localhost:8080.

> **Pengguna Mac/Windows:** Ollama di dalam Docker berjalan tanpa GPU dan bisa lambat. Untuk performa lebih baik, install Ollama langsung dari https://ollama.com, hapus service `ollama` dari `docker-compose.yml`, lalu aplikasi akan otomatis terhubung ke `localhost:11434`.

## Coba lewat API

```bash
# Unggah dokumen
curl -F "file=@sop-hr.pdf" http://localhost:8080/documents

# Daftar dokumen
curl http://localhost:8080/documents

# Bertanya
curl -X POST http://localhost:8080/chat \
  -H "Content-Type: application/json" \
  -d '{"question": "Berapa hari jatah cuti tahunan?"}'

# Hapus dokumen
curl -X DELETE http://localhost:8080/documents/sop-hr.pdf
```

## Konfigurasi penting (`application.yml`)

| Properti | Default | Keterangan |
| --- | --- | --- |
| `CHAT_MODEL` (env) | `llama3.2` | Model chat Ollama. Coba `qwen2.5` untuk bahasa Indonesia yang lebih baik. |
| `EMBEDDING_MODEL` (env) | `nomic-embed-text` | Jika diganti, sesuaikan `dimensions`. |
| `spring.ai.vectorstore.pgvector.dimensions` | `768` | Harus sama dengan dimensi model embedding. |
| `app.rag.top-k` | `5` | Jumlah chunk yang diambil per pertanyaan. |
| `app.rag.similarity-threshold` | `0.5` | Naikkan agar lebih ketat, turunkan jika sering "tidak ditemukan". |

## Ganti ke provider berbayar (Claude/OpenAI/Gemini)

1. Di `pom.xml`, ganti `spring-ai-starter-model-ollama` dengan starter provider yang dipilih (lihat daftar di dokumentasi Spring AI).
2. Ganti blok `spring.ai.ollama` di `application.yml` dengan konfigurasi provider tersebut, dan isi API key lewat environment variable, **jangan di-commit**.
3. Catatan: beberapa provider chat tidak menyediakan model embedding. Kamu bisa tetap memakai Ollama untuk embedding, lalu memilih model chat lewat properti `spring.ai.model.chat` dan `spring.ai.model.embedding`.
4. Jika model embedding berganti, hapus volume database (`docker compose down -v`) karena dimensi vektornya berbeda.

## Menjalankan test

```bash
mvn test
```

## Ide pengembangan berikutnya

- [ ] Dataset evaluasi 30 pertanyaan + skrip untuk menghitung akurasi
- [ ] Bandingkan ukuran chunk (mis. 300 vs 800 token) dan catat hasilnya di README
- [ ] Hybrid search (full-text PostgreSQL + vektor) dan reranking
- [ ] Streaming jawaban (Server-Sent Events)
- [ ] Integration test dengan Testcontainers
- [ ] Deploy ke Cloud Run / ECS dengan Terraform + GitHub Actions

## Catatan versi

Proyek ini memakai **Spring Boot 4.2.0** dan **Spring AI 2.1.0** (rilis November 2026), dengan Java 21.

- Spring AI 2.1 dibangun di atas Spring Boot 4.2, jadi keduanya harus dinaikkan bersamaan.
- Jika perlu tetap di Spring Boot 4.1, pakai Spring AI 2.0.x (2.0.3 berisi perbaikan keamanan yang sama).
- Di Spring AI 2.x, properti model ditulis tanpa segmen `.options` (mis. `spring.ai.ollama.chat.model`).
- Di Spring Boot 4, starter Spring MVC bernama `spring-boot-starter-webmvc`.

Jika ada error kompilasi setelah menaikkan versi, cek [catatan upgrade Spring AI](https://docs.spring.io/spring-ai/reference/upgrade-notes.html).
