import type { Schemas } from "@dbmind/api-client";
import { http, HttpResponse } from "msw";

/** Default happy-path responses, typed with the generated contract. Override per test with server.use(). */
export const fixtures = {
  meta: { version: "0.1.0-test", supportedDatabases: ["POSTGRESQL", "MONGODB"] } satisfies Schemas["Meta"],
  user: {
    id: "0190c2b6-0000-7000-8000-000000000001",
    email: "ann@example.com",
    displayName: "Ann Lee",
  } satisfies Schemas["CurrentUser"],
  workspace: {
    id: "0190c2b6-0000-7000-8000-0000000000aa",
    name: "Payments",
    role: "OWNER",
    createdAt: "2026-12-17T10:00:00Z",
  } satisfies Schemas["Workspace"],
};

export const connectionFixture = {
  id: "0190c2b6-0000-7000-8000-0000000000c1",
  name: "Production DB",
  type: "POSTGRESQL",
  environment: "PRODUCTION",
  status: "PENDING",
  tags: ["core"],
  endpoint: { hosts: "db.internal:5432", databaseName: "shop", username: "reader", tls: true },
  capabilities: [],
  createdAt: "2026-12-17T10:00:00Z",
  updatedAt: "2026-12-17T10:00:00Z",
} satisfies Schemas["Connection"];

/** Path of a page inside the fixture workspace, e.g. `inWorkspace("/schema")`. */
export const inWorkspace = (path = "") => `/w/${fixtures.workspace.id}${path}`;

const unauthenticated = () => problem(401, "auth.unauthenticated", "Sign in to continue.");

export const handlers = [
  http.get("*/api/v1/meta", () => HttpResponse.json(fixtures.meta)),
  http.post("*/api/v1/auth/register", () => new HttpResponse(null, { status: 202 })),
  http.post("*/api/v1/auth/verify-email", () => new HttpResponse(null, { status: 204 })),
  http.post("*/api/v1/auth/verify-email/resend", () => new HttpResponse(null, { status: 202 })),
  http.post("*/api/v1/auth/password/forgot", () => new HttpResponse(null, { status: 202 })),
  http.post("*/api/v1/auth/password/reset", () => new HttpResponse(null, { status: 204 })),
  // Signed out by default; tests that need a session use `signedIn`.
  http.get("*/api/v1/me", unauthenticated),
  http.post("*/api/v1/auth/refresh", () => problem(401, "auth.session_expired", "Your session has ended.")),
  http.post("*/api/v1/auth/login", () => HttpResponse.json(fixtures.user)),
  http.post("*/api/v1/auth/logout", () => new HttpResponse(null, { status: 204 })),
];

/** Handlers for a signed-in user with one workspace: `server.use(...signedIn)`. */
export const signedIn = [
  http.get("*/api/v1/me", () => HttpResponse.json(fixtures.user)),
  http.get("*/api/v1/workspaces", () => HttpResponse.json({ items: [fixtures.workspace] })),
  http.get("*/api/v1/workspaces/:workspaceId", ({ params }) =>
    params.workspaceId === fixtures.workspace.id
      ? HttpResponse.json(fixtures.workspace)
      : problem(404, "workspace.not_found", "This workspace does not exist or you do not have access to it."),
  ),
  http.get("*/api/v1/workspaces/:workspaceId/connections", () => HttpResponse.json({ items: [] })),
  http.get("*/api/v1/workspaces/:workspaceId/connections/:connectionId/discoveries", () =>
    HttpResponse.json({ items: [] }),
  ),
  http.get("*/api/v1/workspaces/:workspaceId/connections/:connectionId/schema", ({ params }) =>
    HttpResponse.json({
      connectionId: String(params.connectionId),
      recentChanges: { since: new Date().toISOString(), total: 0, breaking: 0 },
    } satisfies Partial<Schemas["SchemaSummary"]>),
  ),
];

export function problem(
  status: number,
  code: string,
  detail = "Failed.",
  errors?: Schemas["FieldError"][],
): Response {
  const body: Schemas["Problem"] = { title: "Error", status, code, detail, ...(errors ? { errors } : {}) };
  return HttpResponse.json(body, { status, headers: { "Content-Type": "application/problem+json" } });
}
