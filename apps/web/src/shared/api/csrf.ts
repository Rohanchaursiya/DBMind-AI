import type { Middleware } from "@dbmind/api-client";

const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS"]);
const COOKIE = "XSRF-TOKEN";
export const CSRF_HEADER = "X-XSRF-TOKEN";

export function readCsrfCookie(): string | undefined {
  return document.cookie
    .split("; ")
    .find((entry) => entry.startsWith(`${COOKIE}=`))
    ?.slice(COOKIE.length + 1);
}

/** Any response sets the CSRF cookie; fetch one if the page has not called the API yet. */
async function obtainCsrfToken(origin: string): Promise<string | undefined> {
  await globalThis.fetch(new URL("/api/v1/meta", origin), { credentials: "include" });
  return readCsrfCookie();
}

/**
 * Double-submit CSRF protection: copies the XSRF-TOKEN cookie into a header on every
 * state-changing request. A malicious site can make the browser send cookies, but cannot read them.
 */
export const csrfMiddleware: Middleware = {
  async onRequest({ request }) {
    if (SAFE_METHODS.has(request.method)) {
      return undefined;
    }
    const token = readCsrfCookie() ?? (await obtainCsrfToken(request.url));
    if (token) {
      request.headers.set(CSRF_HEADER, token);
    }
    return request;
  },
};
