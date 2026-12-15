# libs

Technical libraries shared by several services, such as OpenTelemetry configuration or
standard error handling.

Rule: **no shared entities, DTOs or business logic** here (see [ADR-0003](../docs/adr/0003-database-per-service.md)).
Contracts between services are written as OpenAPI specs in each service.

There are no libraries yet; this folder is reserved for an `observability-starter`.
