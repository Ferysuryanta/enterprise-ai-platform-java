# ADR-0003: Satu database per service

**Status:** Diterima

## Konteks

Jika beberapa service membaca tabel yang sama, perubahan skema di satu service bisa merusak service lain,
dan service tidak bisa dirilis atau di-scale secara mandiri.

## Keputusan

Setiap service memiliki database sendiri. Data milik service lain hanya diakses lewat API atau event.
Contoh: `ingest-worker` tidak menulis ke tabel `vector_store` milik knowledge-service secara langsung,
tetapi menerbitkan event `DocumentIndexed`.

## Alternatif

- **Satu database bersama:** lebih sederhana dan mudah join, tetapi menghasilkan "monolit terdistribusi".

## Konsekuensi

- Konsistensi antar service bersifat eventual; alur yang melibatkan beberapa service memakai event.
- Docker Compose menjalankan beberapa container database; gunakan profile agar RAM tetap cukup.
