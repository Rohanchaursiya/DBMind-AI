import type { Capability, Connection, DatabaseType, Environment } from "../api/connections";

export const DATABASE_LABELS: Record<DatabaseType, string> = { POSTGRESQL: "PostgreSQL", MONGODB: "MongoDB" };

export const ENVIRONMENT_LABELS: Record<Environment, string> = {
  PRODUCTION: "Production",
  STAGING: "Staging",
  DEVELOPMENT: "Development",
  TEST: "Test",
};

export const ENVIRONMENTS = Object.keys(ENVIRONMENT_LABELS) as Environment[];

export const STATUS_LABELS: Record<Connection["status"], string> = {
  PENDING: "Not tested yet",
  CONNECTED: "Connected",
  FAILED: "Failed",
  DISCONNECTED: "Disconnected",
};

/** What each capability lets DBMind do, in the user's terms. */
export const CAPABILITY_LABELS: Record<Capability, string> = {
  TEST_CONNECTION: "Connect",
  DISCOVER_SCHEMA: "Read the schema",
  INDEXES: "Read indexes",
  DATABASE_STATS: "Read database size and statistics",
  QUERY_STATS: "Read query statistics",
  ACTIVE_CONNECTIONS: "See active sessions",
  EXECUTION_PLAN: "Explain queries",
  READ_ONLY_QUERY: "Run read-only queries",
};
