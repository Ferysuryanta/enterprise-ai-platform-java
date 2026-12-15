# ADR-0002: Monorepo dengan Maven multi-module

**Status:** Diterima

## Konteks

Semua service ditulis dengan Java dan Spring, dan dikerjakan oleh satu orang.

## Keputusan

Semua service berada di satu repo. `pom.xml` di root adalah parent yang mengatur versi Spring Boot,
Spring AI, dan nantinya Spring Cloud; setiap service adalah modul di `services/<nama>`.

## Alternatif

- **Satu repo per service:** isolasi penuh, tetapi versi library mudah berbeda-beda dan perubahan
  lintas service butuh beberapa pull request.

## Konsekuensi

- Upgrade versi cukup di satu tempat.
- Batas service tetap harus dijaga secara disiplin: tidak ada dependency antar modul service;
  hanya `libs/` yang boleh dipakai bersama, dan isinya bersifat teknis (bukan entity/DTO).
- Dockerfile setiap service memakai root repo sebagai build context.
