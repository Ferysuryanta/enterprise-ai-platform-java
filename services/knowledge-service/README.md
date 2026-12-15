# knowledge-service: Chatbot Dokumen Internal (RAG)

Bagian dari [Enterprise AI Platform](../../README.md). Service ini memiliki database PostgreSQL + pgvector sendiri.

Unggah PDF (SOP, kebijakan HR, manual), lalu tanya dalam bahasa sehari-hari. Jawaban disusun hanya dari isi dokumen dan menyebutkan file serta halaman sumbernya.

**Stack:** Java 21, Spring Boot 4.2, Spring AI 2.1, PostgreSQL + pgvector, Ollama (model lokal gratis), Maven, Docker Compose.

## Alur RAG

```
INGEST   : PDF -> baca per halaman -> pecah jadi chunk -> embedding -> simpan di pgvector
TANYA    : pertanyaan -> [vektor (pgvector) + full-text (PostgreSQL)] -> gabung RRF -> 5 chunk
           -> LLM + konteks -> jawaban + sumber
```

## Hybrid search

Pencarian vektor menangkap makna ("uang saku dinas" ≈ "uang harian"), tetapi sering melewatkan
kata persis seperti kode formulir `FRM-FIN-07` atau angka. Full-text PostgreSQL kebalikannya.
`HybridRetriever` menjalankan keduanya lalu menggabungkan peringkatnya dengan
**Reciprocal Rank Fusion** (skor = Σ 1/(60 + peringkat)), sehingga skor cosine dan `ts_rank`
tidak perlu dinormalisasi.

- Full-text memakai konfigurasi `'simple'` (PostgreSQL tidak punya kamus bahasa Indonesia) dengan
  indeks GIN yang dibuat otomatis saat startup (`FullTextIndexInitializer`).
- Pertanyaan diubah jadi query OR setelah stopword bahasa Indonesia dibuang (`KeywordQuery`);
  hanya huruf dan angka yang lolos, jadi sintaks tsquery tidak bisa disuntikkan.
- Mode diatur lewat `app.rag.retrieval-mode`: `VECTOR`, `KEYWORD`, atau `HYBRID` (default).

## Struktur proyek

```
src/main/java/com/example/ragchat/
├── RagChatApplication.java
├── chat/
│   ├── ChatController.java      POST /chat
│   ├── ChatService.java         inti RAG: retrieve -> augment -> generate
│   └── ContextBuilder.java      menyusun konteks + daftar sumber
├── retrieval/
│   ├── HybridRetriever.java     vektor + full-text, digabung RRF
│   ├── KeywordSearch.java       full-text PostgreSQL di tabel vector_store
│   ├── KeywordQuery.java        pertanyaan -> tsquery aman
│   ├── RankFusion.java          Reciprocal Rank Fusion
│   └── FullTextIndexInitializer.java
├── eval/
│   ├── EvalRunner.java          profil "eval": hitung Hit@1, Hit@k, MRR, akurasi jawaban
│   ├── EvalCase.java
│   └── RetrievalMetrics.java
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

### Prasyarat

- Docker (untuk PostgreSQL + pgvector)
- [Ollama](https://ollama.com) terinstal langsung di laptop (lebih cepat daripada di Docker karena bisa memakai GPU)
- Java 21 dan Maven (hanya untuk Pilihan B)

Unduh model sekali saja:

```bash
ollama pull nomic-embed-text   # embedding, ~270 MB
ollama pull llama3.2           # chat, ~2 GB
```

> **Port database:** container PostgreSQL dipetakan ke port **5436** di laptop, supaya tidak bentrok
> dengan PostgreSQL lokal di port 5432. Di dalam jaringan Docker, aplikasi tetap mengakses `db:5432`.

### Pilihan A: aplikasi di Docker

Dari **root repo**:

```bash
docker compose -f infra/docker-compose/docker-compose.yml --profile app up --build
```

Container aplikasi terhubung ke Ollama di laptop lewat `host.docker.internal:11434`.
Buka http://localhost:8080.

### Pilihan B: development di IDE (disarankan untuk belajar)

1. Jalankan database saja, dari **root repo**:
   ```bash
   docker compose -f infra/docker-compose/docker-compose.yml up -d
   ```
2. Jalankan aplikasi dari IntelliJ (class `RagChatApplication`), atau dari folder `services/knowledge-service`:
   ```bash
   mvn spring-boot:run
   ```
3. Buka http://localhost:8080.

Saat startup, `ModelWarmup` memanggil model embedding dan chat satu kali, supaya pertanyaan
pertama tidak lambat. Matikan dengan `app.rag.warmup=false`.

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
4. Jika model embedding berganti, hapus volume database (`docker compose -f infra/docker-compose/docker-compose.yml down -v` dari root repo) karena dimensi vektornya berbeda.

## Evaluasi

### Hasil

Diukur pada 31 pertanyaan di `eval/questions.csv`, top-k = 5,
model embedding `nomic-embed-text`, model chat `llama3.2`.

| Mode | Hit@1 | Hit@5 | MRR |
| --- | --- | --- | --- |
| VECTOR | 0.00 | 0.00 | 0.00 |
| KEYWORD | 0.00 | 0.00 | 0.00 |
| HYBRID | 0.00 | 0.00 | 0.00 |

Akurasi jawaban (kata kunci muncul di jawaban, mode HYBRID): **0%**

**Temuan:**

- (contoh) Vektor unggul untuk pertanyaan bersinonim, misalnya "uang saku dinas" untuk "uang harian".
- (contoh) Kata kunci unggul untuk kode persis seperti `FRM-HR-01`.
- (contoh) Hybrid menggabungkan keduanya dan menaikkan Hit@1 dari X ke Y.

Detail per pertanyaan ada di [`eval/results.md`](eval/results.md).

## Menjalankan test

```bash
mvn test
```

## Ide pengembangan berikutnya

- [x] Dataset evaluasi 31 pertanyaan + runner untuk menghitung Hit@k, MRR dan akurasi jawaban
- [ ] Bandingkan ukuran chunk (mis. 300 vs 800 token) dan catat hasilnya di README
- [x] Hybrid search (full-text PostgreSQL + vektor, RRF)
- [ ] Reranking (cross-encoder) di atas hasil hybrid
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
