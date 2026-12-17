import type { Schemas } from "@dbmind/api-client";

export type FieldError = Schemas["FieldError"];

/**
 * Every failed API call surfaces as an ApiError. `code` is the server's stable error code
 * (e.g. `connection.name_taken`); UI code branches on it, never on message text.
 */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors: readonly FieldError[];

  constructor(status: number, code: string, message: string, fieldErrors: readonly FieldError[] = []) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }

  /** Builds an ApiError from a response body, accepting non-problem bodies (e.g. a proxy's HTML page). */
  static fromResponse(status: number, body: unknown): ApiError {
    if (isProblem(body)) {
      return new ApiError(status, body.code, body.detail ?? body.title, body.errors ?? []);
    }
    return new ApiError(status, `http.${String(status)}`, `Request failed with status ${String(status)}.`);
  }

  static network(): ApiError {
    return new ApiError(0, "network.unreachable", "Cannot reach the server. Check your connection.");
  }

  get isClientError(): boolean {
    return this.status >= 400 && this.status < 500;
  }
}

function isProblem(body: unknown): body is Schemas["Problem"] {
  if (typeof body !== "object" || body === null) {
    return false;
  }
  const candidate = body as Partial<Record<"code" | "title", unknown>>;
  return typeof candidate.code === "string" && typeof candidate.title === "string";
}
