import createClient from "openapi-fetch";
import type { components, paths } from "./schema";

export type { Middleware } from "openapi-fetch";
export type Schemas = components["schemas"];
export type DatabaseType = Schemas["DatabaseType"];

/**
 * Typed client for the DBMind API.
 *
 * `fetch` is looked up on every call rather than captured once, so anything that wraps the
 * global fetch after the client is created (MSW in tests, tracing in production) still applies.
 */
export function createApiClient(baseUrl: string) {
  return createClient<paths>({
    baseUrl,
    credentials: "include",
    fetch: (request) => globalThis.fetch(request),
  });
}
