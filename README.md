# DBMind AI

AI-powered database intelligence and observability: connect PostgreSQL or MongoDB with a read-only
account, and DBMind discovers the schema, tracks activity and explains it.

## Repository layout

```
apps/
  web/              React + Vite front end                         (pnpm)
  api/              Spring Boot API: auth, tenancy, connections     (Gradle)
  collector/        Spring Boot worker: discovery + telemetry       (Gradle)
  ai/               FastAPI + LangGraph AI service                  (uv)
libs/
  adapter-spi/      Capability contract every database adapter implements
  adapter-postgres/ PostgreSQL adapter
  adapter-mongodb/  MongoDB adapter
  core/             Shared domain code, credential encryption
packages/
  api-client/       TypeScript client generated from contracts/openapi
  config/           Shared tsconfig
contracts/openapi/  API contract (source of truth)
infra/docker/       Local infrastructure and sample databases
docs/adr/           Architecture decision records
```

Stack and the reasons for it: [docs/adr/0001-tech-stack.md](docs/adr/0001-tech-stack.md).

## Prerequisites

- Docker
- Node 22+ (pnpm comes from corepack)
- JDK 21 is optional: Gradle downloads one if missing
- [uv](https://docs.astral.sh/uv/) for the AI service

## Getting started

```bash
cp .env.example .env
make setup       # install dependencies
make infra-up    # app Postgres, Redis, sample databases
make dev-api     # http://localhost:8080  (OpenAPI at /api/openapi)
make dev-web     # http://localhost:5173
make dev-ai      # http://localhost:8000
```

Run `make` to list every target.

### Sample databases

`make infra-up` also starts two databases to connect to from the app, each with a read-only
`dbmind_reader` / `reader` account:

| Engine | Host | Database |
|---|---|---|
| PostgreSQL 17 (with `pg_stat_statements`) | `localhost:5433` | `shop` |
| MongoDB 8 | `localhost:27018` | `shop` |

## Tests

```bash
make test
```

Java integration tests use Testcontainers, so Docker must be running.

## Changing the API

Edit `contracts/openapi/openapi.yaml`, run `make gen`, and commit the regenerated client.
CI fails if the generated client is out of date.
