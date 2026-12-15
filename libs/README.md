# libs

Library teknis yang dipakai bersama oleh beberapa service, misalnya konfigurasi OpenTelemetry atau
error handling standar.

Aturan: **tidak ada entity, DTO, atau logika bisnis bersama** di sini (lihat [ADR-0003](../docs/adr/0003-satu-database-per-service.md)).
Kontrak antar service ditulis sebagai OpenAPI di masing-masing service.

Belum ada library; folder ini disiapkan untuk `observability-starter`.
