import { ErrorState } from "@dbmind/ui";
import { type ErrorComponentProps, useRouter } from "@tanstack/react-router";
import { errorMessage } from "@/shared/api/error-messages";

/** Shown when a route's component or loader throws. Retry re-runs the route's loaders. */
export function RouteErrorPage({ error, reset }: ErrorComponentProps) {
  const router = useRouter();
  return (
    <ErrorState
      description={errorMessage(error)}
      onRetry={() => {
        reset();
        void router.invalidate();
      }}
    />
  );
}
