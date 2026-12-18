-- Database-level statistics, read by the collector with each successful discovery. Kept as history
-- (one reading per run) so that trends can be shown later; the overview reads the latest.
CREATE TABLE database_stats (
    id             uuid        PRIMARY KEY,
    connection_id  uuid        NOT NULL REFERENCES db_connections (id) ON DELETE CASCADE,
    run_id         uuid        REFERENCES discovery_runs (id) ON DELETE SET NULL,
    collected_at   timestamptz NOT NULL
);
CREATE INDEX database_stats_latest_idx ON database_stats (connection_id, collected_at DESC);

-- One row per metric. A metric that is not AVAILABLE has no value and says why.
CREATE TABLE database_stat_values (
    stats_id  uuid             NOT NULL REFERENCES database_stats (id) ON DELETE CASCADE,
    metric    text             NOT NULL,
    status    text             NOT NULL CHECK (status IN ('AVAILABLE', 'UNAVAILABLE', 'NOT_SUPPORTED')),
    value     double precision,
    reason    text,
    PRIMARY KEY (stats_id, metric),
    CHECK ((status = 'AVAILABLE') = (value IS NOT NULL)),
    CHECK (status = 'AVAILABLE' OR reason IS NOT NULL)
);
