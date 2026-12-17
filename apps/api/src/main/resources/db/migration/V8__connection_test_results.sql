-- Outcome of the latest connection test (status, capabilities and last_checked_at already exist).
ALTER TABLE db_connections
    ADD COLUMN server_version text,
    ADD COLUMN last_error text;
