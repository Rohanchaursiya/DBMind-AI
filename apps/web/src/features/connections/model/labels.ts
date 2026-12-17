import type { Connection, DatabaseType, Environment } from "../api/connections";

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
