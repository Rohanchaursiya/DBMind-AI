-- Discovery runs: the history users see AND the job queue the collector works from.
-- The collector claims QUEUED rows with SELECT ... FOR UPDATE SKIP LOCKED, so several collectors can
-- share the queue without taking the same run twice.
CREATE TABLE discovery_runs (
    id             uuid        PRIMARY KEY,
    workspace_id   uuid        NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    connection_id  uuid        NOT NULL REFERENCES db_connections (id) ON DELETE CASCADE,
    status         text        NOT NULL CHECK (status IN ('QUEUED', 'RUNNING', 'SUCCEEDED', 'FAILED')),
    trigger        text        NOT NULL CHECK (trigger IN ('MANUAL', 'CONNECTION_CREATED', 'CONNECTION_RECONFIGURED')),
    requested_by   uuid        REFERENCES users (id) ON DELETE SET NULL,
    queued_at      timestamptz NOT NULL,
    started_at     timestamptz,
    finished_at    timestamptz,
    attempts       integer     NOT NULL DEFAULT 0,
    error          text,
    snapshot_id    uuid,
    entity_count   integer,
    changed        boolean
);
-- At most one queued or running run per connection; enqueueing is idempotent against this index.
CREATE UNIQUE INDEX discovery_runs_one_active_uq ON discovery_runs (connection_id) WHERE status IN ('QUEUED', 'RUNNING');
CREATE INDEX discovery_runs_queue_idx ON discovery_runs (queued_at) WHERE status = 'QUEUED';
CREATE INDEX discovery_runs_connection_idx ON discovery_runs (connection_id, queued_at DESC);

-- A discovered structure. A new snapshot is written only when the structure changed (fingerprint).
CREATE TABLE schema_snapshots (
    id                  uuid        PRIMARY KEY,
    connection_id       uuid        NOT NULL REFERENCES db_connections (id) ON DELETE CASCADE,
    discovered_at       timestamptz NOT NULL,
    fingerprint         text        NOT NULL,
    entity_count        integer     NOT NULL,
    relationship_count  integer     NOT NULL,
    truncated           boolean     NOT NULL
);
CREATE INDEX schema_snapshots_connection_idx ON schema_snapshots (connection_id, discovered_at DESC);
ALTER TABLE discovery_runs
    ADD CONSTRAINT discovery_runs_snapshot_fk FOREIGN KEY (snapshot_id) REFERENCES schema_snapshots (id) ON DELETE SET NULL;

-- Normalised so large schemas can be listed, searched and paged without loading everything.
CREATE TABLE schema_entities (
    id              uuid    PRIMARY KEY,
    snapshot_id     uuid    NOT NULL REFERENCES schema_snapshots (id) ON DELETE CASCADE,
    schema_name     text    NOT NULL,
    name            text    NOT NULL,
    kind            text    NOT NULL CHECK (kind IN ('TABLE', 'PARTITIONED_TABLE', 'VIEW', 'MATERIALIZED_VIEW', 'FOREIGN_TABLE', 'COLLECTION')),
    estimated_rows  bigint,
    size_bytes      bigint,
    comment         text,
    field_count     integer NOT NULL,
    UNIQUE (snapshot_id, schema_name, name)
);

CREATE TABLE schema_fields (
    entity_id       uuid             NOT NULL REFERENCES schema_entities (id) ON DELETE CASCADE,
    position        integer          NOT NULL,
    name            text             NOT NULL,
    data_type       text             NOT NULL,
    nullable        boolean          NOT NULL,
    default_value   text,
    primary_key     boolean          NOT NULL,
    comment         text,
    observed_types  text[]           NOT NULL DEFAULT '{}',
    frequency       double precision,
    PRIMARY KEY (entity_id, position)
);

CREATE TABLE schema_indexes (
    entity_id   uuid    NOT NULL REFERENCES schema_entities (id) ON DELETE CASCADE,
    name        text    NOT NULL,
    fields      text[]  NOT NULL,
    is_unique   boolean NOT NULL,
    is_primary  boolean NOT NULL,
    method      text,
    definition  text,
    PRIMARY KEY (entity_id, name)
);

CREATE TABLE schema_relationships (
    id              uuid             PRIMARY KEY,
    snapshot_id     uuid             NOT NULL REFERENCES schema_snapshots (id) ON DELETE CASCADE,
    from_entity_id  uuid             NOT NULL REFERENCES schema_entities (id) ON DELETE CASCADE,
    from_fields     text[]           NOT NULL,
    to_entity_id    uuid             NOT NULL REFERENCES schema_entities (id) ON DELETE CASCADE,
    to_fields       text[]           NOT NULL,
    origin          text             NOT NULL CHECK (origin IN ('CONFIRMED', 'INFERRED')),
    name            text,
    confidence      double precision
);
CREATE INDEX schema_relationships_snapshot_idx ON schema_relationships (snapshot_id);
CREATE INDEX schema_relationships_from_idx ON schema_relationships (from_entity_id);
CREATE INDEX schema_relationships_to_idx ON schema_relationships (to_entity_id);
