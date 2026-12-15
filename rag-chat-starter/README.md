# RAG Chat: Chatbot Dokumen Internal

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

## Evaluasi

Folder `eval/` berisi 3 dokumen kebijakan fiktif (cuti, perjalanan dinas, keamanan IT; dibuat
dengan `eval/make_docs.py`) dan 31 pertanyaan bahasa sehari-hari di `eval/questions.csv`, masing-masing
dengan file dan halaman yang benar serta kata kunci yang harus muncul di jawaban.

```bash
docker compose up -d                       # pakai database kosong agar hasil tidak tercampur
mvn spring-boot:run -Dspring-boot.run.profiles=eval
# sekaligus menilai jawaban LLM (lebih lama):
mvn spring-boot:run -Dspring-boot.run.profiles=eval -Dspring-boot.run.arguments=--app.eval.generate=true
```

Hasilnya ditulis ke `eval/results.md`: Hit@1, Hit@5 dan MRR untuk mode VECTOR, KEYWORD dan HYBRID,
daftar pertanyaan yang meleset, dan (opsional) persentase jawaban yang memuat kata kunci.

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
