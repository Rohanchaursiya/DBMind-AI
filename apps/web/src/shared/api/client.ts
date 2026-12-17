import { createApiClient } from "@dbmind/api-client";
import { ApiError } from "./api-error";
import { csrfMiddleware } from "./csrf";
import { sessionMiddleware } from "./session";

/** The app's single API client. In development Vite proxies /api to the Spring Boot API. */
export const api = createApiClient(import.meta.env.VITE_API_BASE_URL ?? window.location.origin);

// Order matters: the CSRF header is added first, so a replayed request carries it too.
api.use(csrfMiddleware, sessionMiddleware);

type ApiResult<T> =
  { data: T; error?: never; response: Response } | { data?: never; error: unknown; response: Response };

/**
 * Turns openapi-fetch's `{ data, error }` result into a value or a thrown ApiError, which is what
 * TanStack Query expects from a query or mutation function.
 */
export async function unwrap<T>(request: Promise<ApiResult<T>>): Promise<T> {
  let result: ApiResult<T>;
  try {
    result = await request;
  } catch {
    throw ApiError.network();
  }
  if (result.error !== undefined || !result.response.ok) {
    throw ApiError.fromResponse(result.response.status, result.error);
  }
  return result.data as T;
}
