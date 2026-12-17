import { toast } from "@dbmind/ui";
import { MutationCache, QueryCache, QueryClient } from "@tanstack/react-query";
import { ApiError } from "./api-error";
import { errorMessage } from "./error-messages";

declare module "@tanstack/react-query" {
  // Declaration merging requires `interface`.
  // eslint-disable-next-line @typescript-eslint/consistent-type-definitions
  interface Register {
    defaultError: ApiError;
    queryMeta: {
      /** The query is expected to fail when signed out (e.g. "who am I?"); that is not a lost session. */
      allowAnonymous?: boolean;
    };
    mutationMeta: {
      /** Set when the caller shows the error itself (e.g. field errors in a form): no toast. */
      handlesError?: boolean;
    };
  }
}

const SESSION_ENDED_CODES = new Set(["auth.unauthenticated", "auth.session_expired"]);

/** The session is gone and could not be renewed (the API client already tried). */
export function isSessionEnded(error: unknown): boolean {
  return error instanceof ApiError && error.status === 401 && SESSION_ENDED_CODES.has(error.code);
}

type QueryClientOptions = {
  /** Called when a request that needs a session fails because there is none any more. */
  onSessionEnded?: () => void;
};

/**
 * Error policy:
 * - a lost session sends the user to sign-in, whichever query or mutation noticed it;
 * - queries render their own error state (ErrorState with retry), so they never toast;
 * - mutations toast their error unless the caller opts out with `meta.handlesError`;
 * - 4xx responses are not retried, since repeating the same request cannot succeed.
 */
export function createQueryClient({ onSessionEnded }: QueryClientOptions = {}): QueryClient {
  return new QueryClient({
    queryCache: new QueryCache({
      onError: (error, query) => {
        if (isSessionEnded(error) && query.meta?.allowAnonymous !== true) {
          onSessionEnded?.();
        }
      },
    }),
    mutationCache: new MutationCache({
      onError: (error, _variables, _context, mutation) => {
        if (isSessionEnded(error)) {
          onSessionEnded?.();
          return;
        }
        if (mutation.meta?.handlesError !== true) {
          toast.error(errorMessage(error));
        }
      },
    }),
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        retry: (failureCount, error) =>
          !(error instanceof ApiError && error.isClientError) && failureCount < 2,
      },
    },
  });
}
