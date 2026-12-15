# ADR-0004: Hybrid search dengan Reciprocal Rank Fusion

**Status:** Diterima

## Konteks

Pencarian vektor menangkap makna dan sinonim, tetapi sering melewatkan istilah persis seperti kode formulir
dan angka. Full-text PostgreSQL kebalikannya.

## Keputusan

knowledge-service menjalankan pencarian vektor (pgvector) dan full-text (PostgreSQL, konfigurasi `simple`)
lalu menggabungkan peringkatnya dengan Reciprocal Rank Fusion: skor = Σ 1 / (60 + peringkat).

## Alternatif

- **Vektor saja:** lemah untuk istilah persis.
- **Menjumlahkan skor ternormalisasi:** skor cosine dan `ts_rank` punya skala berbeda sehingga butuh penyetelan bobot.
- **Vector database terpisah:** belum perlu pada skala data saat ini; pgvector menjaga data relasional dan vektor di satu tempat.

## Konsekuensi

- Mode pencarian bisa dibandingkan (`VECTOR`, `KEYWORD`, `HYBRID`) dengan dataset evaluasi di `services/knowledge-service/eval`.
- Reranking (cross-encoder) dapat ditambahkan di atas hasil hybrid.
