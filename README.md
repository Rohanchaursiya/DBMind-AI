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
  ui/               Design system: primitives, patterns, tokens (Storybook)
  api-client/       TypeScript client generated from contracts/openapi
  config/           Shared tsconfig
contracts/openapi/  API contract (source of truth)
infra/docker/       Local infrastructure and sample databases
docs/adr/           Architecture decision records
```

Stack and the reasons for it: [docs/adr/0001-tech-stack.md](docs/adr/0001-tech-stack.md).
How background discovery works: [docs/adr/0003-collector-and-discovery-queue.md](docs/adr/0003-collector-and-discovery-queue.md).
How code is structured (backend modules, frontend layers, error handling):
[docs/adr/0002-code-architecture.md](docs/adr/0002-code-architecture.md).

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
make dev-api     # http://localhost:8080  (contract at /api/openapi.yaml)
make dev-web     # http://localhost:5173
make dev-collector # discovery worker (needs the API to have created the database and keyset)
make dev-ai      # http://localhost:8000
```

Run `make` to list every target. Other useful ones: `make storybook` (design system at
http://localhost:6006), `make lint`, `make test-e2e`. Emails sent in development appear in
Mailpit at http://localhost:8025.

### Connection secrets

Database passwords and MongoDB connection strings are encrypted with a Tink keyset
(`CREDENTIALS_KEYSET_PATH`). Locally the API creates one on first start (in Docker it lives in the
`api-secrets` volume). In production, provide the keyset from a secret store and keep
`CREDENTIALS_CREATE_IF_MISSING=false`: losing the keyset makes every stored secret unreadable.

### Which hosts the API may connect to

To protect internal networks, the API refuses to connect to loopback and private addresses unless
`CONNECTIONS_ALLOW_PRIVATE_NETWORKS=true`. Docker Compose sets it so the sample databases can be
tested; leave it unset on a shared deployment.

### Sample databases

`make infra-up` also starts two databases to connect to from the app, each with a read-only
`dbmind_reader` / `reader` account:

| Engine | Host | Database |
|---|---|---|
| PostgreSQL 17 (with `pg_stat_statements`) | `localhost:5433` | `shop` |
| MongoDB 8 | `localhost:27018` | `shop` |

## Tests and checks

```bash
make lint        # ESLint (including layer boundaries) + Prettier
make test        # unit and integration tests for all apps
make test-e2e    # Playwright tests (browser smoke tests)
```

The full-stack Playwright journey (sign-up through discovery, Schema Explorer, change history
and the Overview) needs the whole stack: the API, the collector, their database, Redis, Mailpit
and both sample databases:

```bash
docker compose -f infra/docker/compose.yml --profile apps up -d --build
E2E_FULL_STACK=1 pnpm test:e2e
```

Without `E2E_FULL_STACK=1` the journey is reported as skipped, not passed. It adds a column to
the sample Postgres database to test change history, and removes it afterwards.

Playwright starts its own dev server. If `pnpm dev` is already running, point the tests at it
instead (Vite allows only one dev server per project): `E2E_BASE_URL=http://localhost:5173`.

Java integration tests use Testcontainers, so Docker must be running. A pre-commit hook lints and
formats staged files.

## Changing the API

Edit `contracts/openapi/openapi.yaml`, run `make gen`, and commit the regenerated client.
CI fails if the generated client is out of date.
