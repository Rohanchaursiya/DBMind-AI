import { ErrorState, Skeleton } from "@dbmind/ui";
import { errorMessage } from "@/shared/api/error-messages";
import { useDiscoveryRuns, useStartDiscovery } from "../api/discovery";
import { DiscoveryCard } from "./DiscoveryCard";

type ConnectionDiscoveryProps = {
  workspaceId: string;
  connectionId: string;
  canStart: boolean;
};

/** Container: discovery runs of one connection, refreshed while one is in progress. */
export function ConnectionDiscovery({ workspaceId, connectionId, canStart }: ConnectionDiscoveryProps) {
  const runs = useDiscoveryRuns(workspaceId, connectionId);
  const start = useStartDiscovery(workspaceId, connectionId);

  if (runs.isPending) {
    return <Skeleton className="h-40" />;
  }
  if (runs.isError) {
    return <ErrorState description={errorMessage(runs.error)} onRetry={() => void runs.refetch()} />;
  }
  return (
    <DiscoveryCard
      runs={runs.data}
      canStart={canStart}
      starting={start.isPending}
      onStart={() => {
        start.mutate();
      }}
    />
  );
}
