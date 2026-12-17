import { toast } from "@dbmind/ui";
import { MutationCache, QueryClient } from "@tanstack/react-query";
import { ApiError } from "./api-error";
import { errorMessage } from "./error-messages";

declare module "@tanstack/react-query" {
  // Declaration merging requires `interface`.
  // eslint-disable-next-line @typescript-eslint/consistent-type-definitions
  interface Register {
    defaultError: ApiError;
    mutationMeta: {
      /** Set when the caller shows the error itself (e.g. field errors in a form): no toast. */
      handlesError?: boolean;
    };
  }
}

/**
 * Error policy:
 * - queries render their own error state (ErrorState with retry), so they never toast;
 * - mutations toast their error unless the caller opts out with `meta.handlesError`;
 * - 4xx responses are not retried, since repeating the same request cannot succeed.
 */
export function createQueryClient(): QueryClient {
  return new QueryClient({
    mutationCache: new MutationCache({
      onError: (error, _variables, _context, mutation) => {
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
