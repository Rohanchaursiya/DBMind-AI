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
};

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

/** Handlers for a signed-in user: `server.use(...signedIn)`. */
export const signedIn = [http.get("*/api/v1/me", () => HttpResponse.json(fixtures.user))];

export function problem(
  status: number,
  code: string,
  detail = "Failed.",
  errors?: Schemas["FieldError"][],
): Response {
  const body: Schemas["Problem"] = { title: "Error", status, code, detail, ...(errors ? { errors } : {}) };
  return HttpResponse.json(body, { status, headers: { "Content-Type": "application/problem+json" } });
}
