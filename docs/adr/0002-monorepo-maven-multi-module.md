# ADR-0002: Monorepo with Maven multi-module

**Status:** Accepted

## Context

All services are written in Java with Spring and are developed by one person.

## Decision

All services live in one repository. The root `pom.xml` is the parent that manages the Spring Boot,
Spring AI and, later, Spring Cloud versions; each service is a module under `services/<name>`.

## Alternatives

- **One repository per service:** full isolation, but library versions drift easily and cross-service
  changes need several pull requests.

## Consequences

- Version upgrades happen in one place.
- Service boundaries still need discipline: service modules never depend on each other;
  only `libs/` may be shared, and it holds technical code only (no entities or DTOs).
- Each service's Dockerfile uses the repo root as its build context.
