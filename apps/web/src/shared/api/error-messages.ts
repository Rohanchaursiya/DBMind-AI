import { ApiError } from "./api-error";

/**
 * User-facing messages for error codes that need wording different from the server's detail.
 * Add entries as features introduce codes; anything not listed falls back to the server message.
 */
const MESSAGES: Readonly<Record<string, string>> = {
  "auth.unauthenticated": "Your session has ended. Please sign in again.",
  "auth.csrf_invalid": "Your session is out of date. Reload the page and try again.",
  "auth.forbidden": "You do not have permission to do this.",
  "internal.error": "Something went wrong on our side. Please try again.",
  "network.unreachable": "Cannot reach the server. Check your connection.",
};

const FALLBACK = "Something went wrong. Please try again.";

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return MESSAGES[error.code] ?? error.message;
  }
  return FALLBACK;
}
