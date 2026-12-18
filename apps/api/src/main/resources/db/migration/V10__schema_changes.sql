-- What changed between two consecutive snapshots of a connection. Written by the collector in the
-- same transaction as the new snapshot. The first snapshot is the baseline and has no changes.
CREATE TABLE schema_changes (
    id                    uuid        PRIMARY KEY,
    connection_id         uuid        NOT NULL REFERENCES db_connections (id) ON DELETE CASCADE,
    snapshot_id           uuid        NOT NULL REFERENCES schema_snapshots (id) ON DELETE CASCADE,
    previous_snapshot_id  uuid        REFERENCES schema_snapshots (id) ON DELETE SET NULL,
    detected_at           timestamptz NOT NULL,
    change_type           text        NOT NULL,
    schema_name           text        NOT NULL,
    entity_name           text        NOT NULL,
    item                  text,
    before_value          text,
    after_value           text,
    breaking              boolean     NOT NULL,
    position              integer     NOT NULL
);
-- Newest first, stable within one detection (position keeps the diff's order).
CREATE INDEX schema_changes_timeline_idx ON schema_changes (connection_id, detected_at DESC, position);
