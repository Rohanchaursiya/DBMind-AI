# ADR 0004: Database statistics and honest missing values

- Status: Accepted
- Date: 2026-12-18

## Context

The Overview page shows a database's size, counts and activity. What can be measured differs by
engine and by the permissions of the account DBMind was given. The PRD requires that a metric that
could not be read is never shown as zero.

## Decision

1. **A fixed, engine-neutral set of metrics.** `collectStats()` in the adapter SPI returns every
   `MetricKey` (size, index size and count, estimated rows, connections, cache hit ratio, uptime),
   each with a unit and a status: `AVAILABLE` (with a value), `UNAVAILABLE` (could be read, was not:
   missing permission, no data yet) or `NOT_SUPPORTED` (the engine cannot measure it). A metric
   without a value always carries a reason a user can act on ("Grant the clusterMonitor role...").
   The `Metric` type enforces this, and so does the database (check constraints).
2. **Measured one at a time.** Each query is isolated, so one missing permission or timeout makes
   only its own metrics unavailable. Unknown is not zero: Postgres row estimates are unavailable
   until tables are analyzed, rather than summed to 0.
3. **Read from the engine's statistics only.** `pg_catalog`, `pg_stat_*`, `dbStats` and
   `serverStatus`. No table is scanned.
4. **Collected with each successful discovery,** in the collector, and stored in the same
   transaction as the run's outcome. A statistics failure does not fail the discovery. There is no
   separate schedule yet: periodic collection arrives with activity monitoring in Phase 2, on the
   same tables.
5. **Kept as history.** One reading per run (`database_stats`, `database_stat_values`), so trends
   can be shown later. The overview reads the latest reading and lists every metric the API knows;
   a metric missing from the reading is unavailable, and one the API does not know is ignored, so
   collector and API can be upgraded independently.

## Consequences

- Figures are as fresh as the last discovery; the page says when they were measured.
- New metrics are added to `MetricKey`, both adapters and the contract enum together.
