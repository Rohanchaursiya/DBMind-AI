import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { server } from "@/shared/test/server";
import { api, unwrap } from "./client";

const user = { id: "00000000-0000-0000-0000-000000000001", email: "ann@example.com", displayName: "Ann" };

beforeEach(() => {
  document.cookie = "XSRF-TOKEN=test-csrf";
});

describe("session middleware", () => {
  it("refreshes once and replays the request after a 401", async () => {
    let meCalls = 0;
    const refresh = vi.fn(() => new HttpResponse(null, { status: 204 }));
    server.use(
      http.get("*/api/v1/me", () =>
        ++meCalls === 1 ? new HttpResponse(null, { status: 401 }) : HttpResponse.json(user),
      ),
      http.post("*/api/v1/auth/refresh", refresh),
    );

    await expect(unwrap(api.GET("/api/v1/me"))).resolves.toEqual(user);
    expect(refresh).toHaveBeenCalledOnce();
  });

  it("shares one refresh between concurrent requests", async () => {
    let refreshed = false;
    const refresh = vi.fn(async () => {
      await new Promise((resolve) => setTimeout(resolve, 20));
      refreshed = true;
      return new HttpResponse(null, { status: 204 });
    });
    server.use(
      http.get("*/api/v1/me", () =>
        refreshed ? HttpResponse.json(user) : new HttpResponse(null, { status: 401 }),
      ),
      http.post("*/api/v1/auth/refresh", refresh),
    );

    await Promise.all([
      unwrap(api.GET("/api/v1/me")),
      unwrap(api.GET("/api/v1/me")),
      unwrap(api.GET("/api/v1/me")),
    ]);
    expect(refresh).toHaveBeenCalledOnce();
  });

  it("passes the 401 on when the refresh fails", async () => {
    server.use(
      http.get("*/api/v1/me", () => new HttpResponse(null, { status: 401 })),
      http.post("*/api/v1/auth/refresh", () => new HttpResponse(null, { status: 401 })),
    );

    await expect(unwrap(api.GET("/api/v1/me"))).rejects.toMatchObject({ status: 401 });
  });

  it("does not try to refresh when the sign-in itself fails", async () => {
    const refresh = vi.fn(() => new HttpResponse(null, { status: 204 }));
    server.use(
      http.post("*/api/v1/auth/login", () => new HttpResponse(null, { status: 401 })),
      http.post("*/api/v1/auth/refresh", refresh),
    );

    await expect(
      unwrap(api.POST("/api/v1/auth/login", { body: { email: "a@b.co", password: "x" } })),
    ).rejects.toMatchObject({ status: 401 });
    expect(refresh).not.toHaveBeenCalled();
  });
});

describe("csrf middleware", () => {
  it("sends the CSRF cookie as a header on state-changing requests only", async () => {
    const seen: (string | null)[] = [];
    server.use(
      http.post("*/api/v1/auth/logout", ({ request }) => {
        seen.push(request.headers.get("X-XSRF-TOKEN"));
        return new HttpResponse(null, { status: 204 });
      }),
      http.get("*/api/v1/meta", ({ request }) => {
        seen.push(request.headers.get("X-XSRF-TOKEN"));
        return HttpResponse.json({ version: "1", supportedDatabases: [] });
      }),
    );

    await unwrap(api.POST("/api/v1/auth/logout", {}));
    await unwrap(api.GET("/api/v1/meta"));

    expect(seen).toEqual(["test-csrf", null]);
  });
});
