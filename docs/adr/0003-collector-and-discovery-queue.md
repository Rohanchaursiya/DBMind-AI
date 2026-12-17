# ADR 0003: The collector and the discovery queue

- Status: Accepted
- Date: 2026-12-17

## Context

Reading a customer database's structure takes seconds to minutes, must not block API requests, and
needs the connection's decrypted credentials. The collector (`apps/collector`) is a separate
deployable so it can later run inside a customer's network (self-hosted collector).

## Decision

1. **The run table is the queue.** `discovery_runs` holds the history users see and is the work
   queue. The API inserts QUEUED rows; the collector claims the oldest with
   `UPDATE ... WHERE id = (SELECT ... FOR UPDATE SKIP LOCKED LIMIT 1)`, which is atomic and safe with
   several collectors. A partial unique index allows one QUEUED/RUNNING run per connection, so
   enqueueing is idempotent. A reaper fails runs left RUNNING by a collector that died.
   We chose this over JobRunr (planned earlier): the table was needed anyway, there is no extra
   framework or Spring Boot 4 compatibility risk, and the behaviour is plain SQL that tests can drive.
2. **Shared database, single owner of the schema.** Collector and API use the same PostgreSQL. The
   API owns all migrations (Flyway); the collector never migrates and writes only `discovery_runs`
   status and the `schema_*` tables. Collector tests build their database from the API's migrations.
3. **Only the collector decrypts credentials for discovery.** It reads the keyset the API created
   (mounted read-only) and applies the same SSRF policy as the API (`libs/core` `HostPolicy`),
   because saving a connection does not check its host; only testing and discovery connect.
4. **Snapshots are written only when the structure changes.** `SchemaModel.fingerprint()` hashes the
   structure (not volatile statistics); an unchanged database reuses the latest snapshot.
5. **Extension-owned objects are not part of the schema** (e.g. `pg_stat_statements` views).
6. **MongoDB structure is inferred from a sample.** Each collection is described from `$sample`
   (1,000 documents): field paths (array elements share their array's path, as in queries), every
   type seen, and the share of documents containing the field. References are guessed from ObjectId
   fields named after a collection (`userId` → `users`) and kept only if at least half of the sampled
   ids exist there; they are stored as INFERRED with that share as confidence, never as confirmed.
   Because samples are random, the fingerprint counts only sampled fields present in at least 5% of
   documents, by dominant type, so sampling noise is not mistaken for a schema change.

## Consequences

- Scaling discovery means running more collectors; each takes one run at a time.
- The `schema_*` tables are a contract between the two apps; changes go through an API migration
  and both apps' tests.
- When the collector moves into customer networks, the queue moves behind an API endpoint instead
  of shared database access; the worker code stays the same.
