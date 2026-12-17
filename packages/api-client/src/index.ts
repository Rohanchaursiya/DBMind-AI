import createClient from "openapi-fetch";
import type { components, paths } from "./schema";

export type Schemas = components["schemas"];
export type DatabaseType = Schemas["DatabaseType"];

/** Typed client for the DBMind API. Same-origin by default; Vite proxies /api in dev. */
export function createApiClient(baseUrl = "") {
  return createClient<paths>({ baseUrl, credentials: "include" });
}
