import type { Middleware } from "@dbmind/api-client";
import { CSRF_HEADER, readCsrfCookie } from "./csrf";

const SESSION_ENDPOINTS = "/api/v1/auth/";

let refreshInFlight: Promise<boolean> | undefined;

/** One refresh at a time: concurrent 401s all wait for the same refresh call. */
function refreshSession(origin: string): Promise<boolean> {
  refreshInFlight ??= globalThis
    .fetch(new URL(`${SESSION_ENDPOINTS}refresh`, origin), {
      method: "POST",
      credentials: "include",
      headers: { [CSRF_HEADER]: readCsrfCookie() ?? "" },
    })
    .then((response) => response.ok)
    .catch(() => false)
    .finally(() => {
      refreshInFlight = undefined;
    });
  return refreshInFlight;
}

const replayable = new WeakMap<Request, Request>();

function isSessionEndpoint(request: Request): boolean {
  return new URL(request.url).pathname.startsWith(SESSION_ENDPOINTS);
}

/**
 * Access tokens live 15 minutes. When a request fails with 401, renew the session with the refresh
 * cookie and replay the request once. If renewal fails, the 401 reaches the caller; the query
 * client decides what that means (see `createQueryClient`).
 */
export const sessionMiddleware: Middleware = {
  onRequest({ request }) {
    if (!isSessionEndpoint(request)) {
      // The body of the original is consumed when it is sent; keep a copy for the replay.
      replayable.set(request, request.clone());
    }
    return undefined;
  },
  async onResponse({ request, response }) {
    const replay = replayable.get(request);
    replayable.delete(request);
    if (response.status !== 401 || !replay) {
      return undefined;
    }
    return (await refreshSession(request.url)) ? globalThis.fetch(replay) : undefined;
  },
};
