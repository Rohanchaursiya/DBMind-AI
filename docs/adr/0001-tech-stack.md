# ADR 0001: Technology stack and monorepo layout

- Status: Accepted
- Date: 2026-12-17

## Context

DBMind AI connects to customer databases (PostgreSQL and MongoDB first), discovers their schema,
collects telemetry, and explains it with AI. The PRD proposes React, Spring Boot, a Python AI
service, PostgreSQL, ClickHouse, Redis and Kafka. We need a stack that ships Phase 1 quickly and
reaches Phase 4 (self-hosted collectors, RBAC, more engines) without rewrites.

## Decision

| Layer | Choice |
|---|---|
| Web | React 19 + TypeScript + Vite (SPA), Tailwind 4, TanStack Router + Query |
| Diagrams / charts | React Flow + ELK.js; Apache ECharts |
| API | Java 21, Spring Boot 4, Gradle multi-module, virtual threads |
| Collector | Separate Spring Boot app sharing the adapter modules |
| AI service | Python 3.12, FastAPI, LangGraph, uv; Claude behind a provider interface |
| App database | PostgreSQL 17 + Flyway + pgvector |
| Analytics | ClickHouse, introduced in Phase 2 |
| Cache / jobs | Redis; JobRunr for discovery and collection jobs |
| Credentials | Tink AES-256-GCM, bound to the connection id; KMS-wrapped keyset in AWS |
| Contract | OpenAPI in `contracts/`; TypeScript client generated with openapi-typescript |
| Infra | Docker Compose locally; AWS ECS Fargate, RDS, ElastiCache, ClickHouse Cloud, Terraform |

### Changes from the PRD

1. **No Kafka for the MVP.** Collectors write batches to ClickHouse through a `TelemetrySink`
   interface. Kafka goes behind that interface when ingestion volume needs it.
2. **ClickHouse starts in Phase 2.** Phase 1 has no telemetry.
3. **The collector is its own deployable from day one,** so it can later run inside customer
   networks (self-hosted collector) without being extracted from the API.
4. **Query safety lives in Java, not in the AI service.** The AI service never receives credentials
   or opens connections to customer databases. It calls internal API tools (`getSchema`,
   `getMetrics`, `runReadOnlyQuery`). The API parses SQL with JSqlParser and runs it in a read-only
   transaction with `statement_timeout` and a row limit; MongoDB pipelines are restricted to
   allowed stages (no `$out` / `$merge`) with `maxTimeMS`.

### Engine-specific requirements

- PostgreSQL: the account needs `pg_monitor`; query analytics needs `pg_stat_statements`.
  DBMind runs plain `EXPLAIN` by default; `EXPLAIN ANALYZE` executes the query and is opt-in only.
- MongoDB: the account needs `read` plus `clusterMonitor`. Enabling the profiler requires write
  access, so slow-query data comes from `$currentOp`, server logs or the Atlas API.
- Unavailable features are reported as adapter capabilities and shown as "not available", never as zero.

## Consequences

- Three toolchains (pnpm, Gradle, uv); the root `Makefile` is the single entry point.
- TypeScript is pinned to 5.9 across the monorepo (pnpm catalog). typescript-eslint and
  openapi-typescript use the TypeScript compiler API, which TypeScript 7 no longer provides;
  revisit when they support it. (Updated in ADR 0002.)
- Adding a database engine means adding one `libs/adapter-*` module; nothing else changes.
