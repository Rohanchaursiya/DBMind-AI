-- Values the API accepts, enforced by the database as well.
ALTER TABLE db_connections
    ADD CONSTRAINT db_connections_environment_check
        CHECK (environment IN ('PRODUCTION', 'STAGING', 'DEVELOPMENT', 'TEST')),
    ADD CONSTRAINT db_connections_tags_check CHECK (cardinality(tags) <= 10);

-- Connection names are unique per workspace regardless of case (replaces the case-sensitive constraint).
ALTER TABLE db_connections DROP CONSTRAINT db_connections_workspace_id_name_key;
CREATE UNIQUE INDEX db_connections_workspace_name_uq ON db_connections (workspace_id, lower(name));
