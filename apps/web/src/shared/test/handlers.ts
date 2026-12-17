import type { Schemas } from "@dbmind/api-client";
import { http, HttpResponse } from "msw";

/** Default happy-path responses, typed with the generated contract. Override per test with server.use(). */
export const fixtures = {
  meta: { version: "0.1.0-test", supportedDatabases: ["POSTGRESQL", "MONGODB"] } satisfies Schemas["Meta"],
};

export const handlers = [http.get("*/api/v1/meta", () => HttpResponse.json(fixtures.meta))];

export function problem(status: number, code: string, detail = "Failed."): Response {
  const body: Schemas["Problem"] = { title: "Error", status, code, detail };
  return HttpResponse.json(body, { status, headers: { "Content-Type": "application/problem+json" } });
}
