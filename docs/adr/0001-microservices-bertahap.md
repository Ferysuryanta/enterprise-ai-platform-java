# ADR-0001: Microservices bertahap dengan strangler pattern

**Status:** Diterima

## Konteks

Platform dimulai sebagai satu aplikasi RAG. Rencana berikutnya menambah tool calling, MCP server,
AI gateway, dan ingest asinkron, yang punya kebutuhan scaling dan siklus rilis berbeda.

## Keputusan

Platform dikembangkan menjadi microservices **secara bertahap**. Satu service dipisahkan setiap kali
ada alasan teknis yang jelas (beban berbeda, siklus rilis berbeda, atau kebijakan yang harus terpusat).
Urutannya: ai-gateway-service, ingest-worker + Kafka, api-gateway + Keycloak, assistant-service +
order-service, mcp-server, lalu Kubernetes.

## Alternatif

- **Tetap monolit modular:** paling sederhana, tetapi tidak memperlihatkan pola terdistribusi
  (event, gateway, ketahanan antar service) yang dibutuhkan untuk tujuan portofolio.
- **Memecah semua service sekaligus:** risiko tinggi; banyak hal baru (Kafka, gateway, tracing)
  harus benar bersamaan sebelum apa pun berjalan.

## Konsekuensi

- Setiap pemisahan dicatat sebagai ADR baru dengan alasan dan dampaknya.
- Latensi antar service harus diukur (p95) sebelum dan sesudah pemisahan.
- OpenTelemetry wajib dipasang sejak service kedua.
