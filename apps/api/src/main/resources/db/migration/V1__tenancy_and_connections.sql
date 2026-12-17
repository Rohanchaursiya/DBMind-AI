-- Tenancy: organization -> workspace -> database connection.
-- Every tenant-owned row carries workspace_id so queries can always be scoped.

CREATE TABLE organizations (
    id          uuid PRIMARY KEY,
    name        text        NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id              uuid PRIMARY KEY,
    email           text        NOT NULL,
    display_name    text,
    password_hash   text,
    email_verified  boolean     NOT NULL DEFAULT false,
    created_at      timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX users_email_uq ON users (lower(email));

CREATE TABLE workspaces (
    id               uuid PRIMARY KEY,
    organization_id  uuid        NOT NULL REFERENCES organizations (id) ON DELETE CASCADE,
    name             text        NOT NULL,
    created_at       timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE workspace_members (
    workspace_id  uuid NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id       uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role          text NOT NULL CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER', 'VIEWER')),
    created_at    timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (workspace_id, user_id)
);

CREATE TABLE db_connections (
    id                     uuid PRIMARY KEY,
    workspace_id           uuid        NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    name                   text        NOT NULL,
    db_type                text        NOT NULL CHECK (db_type IN ('POSTGRESQL', 'MONGODB')),
    environment            text        NOT NULL,
    host                   text,
    port                   integer,
    database_name          text,
    username               text,
    tls_enabled            boolean     NOT NULL DEFAULT true,
    -- AES-256-GCM ciphertext of the secret part (password or full URI), bound to this row's id.
    credentials_encrypted  bytea       NOT NULL,
    status                 text        NOT NULL DEFAULT 'PENDING'
                           CHECK (status IN ('PENDING', 'CONNECTED', 'FAILED', 'DISCONNECTED')),
    capabilities           text[]      NOT NULL DEFAULT '{}',
    tags                   text[]      NOT NULL DEFAULT '{}',
    last_checked_at        timestamptz,
    created_at             timestamptz NOT NULL DEFAULT now(),
    updated_at             timestamptz NOT NULL DEFAULT now(),
    UNIQUE (workspace_id, name)
);

CREATE TABLE audit_log (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id  uuid REFERENCES workspaces (id) ON DELETE SET NULL,
    actor_id      uuid REFERENCES users (id) ON DELETE SET NULL,
    action        text        NOT NULL,
    target_type   text,
    target_id     text,
    metadata      jsonb       NOT NULL DEFAULT '{}',
    created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX audit_log_workspace_time_idx ON audit_log (workspace_id, created_at DESC);
