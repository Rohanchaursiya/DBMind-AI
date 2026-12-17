import type { Schemas } from "@dbmind/api-client";
import { queryOptions, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, unwrap } from "@/shared/api/client";

export type DiscoveryRun = Schemas["DiscoveryRun"];

const ACTIVE: ReadonlySet<DiscoveryRun["status"]> = new Set(["QUEUED", "RUNNING"]);
export const isActive = (run: DiscoveryRun | undefined) => run !== undefined && ACTIVE.has(run.status);

/** How often to refresh while a run is in progress. */
const POLL_MS = 2000;

export const discoveryKeys = {
  runs: (workspaceId: string, connectionId: string) =>
    ["workspaces", workspaceId, "connections", connectionId, "discoveries"] as const,
};

export const discoveryRunsQueryOptions = (workspaceId: string, connectionId: string) =>
  queryOptions({
    queryKey: discoveryKeys.runs(workspaceId, connectionId),
    queryFn: async () =>
      (
        await unwrap(
          api.GET("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/discoveries", {
            params: { path: { workspaceId, connectionId }, query: { limit: 5 } },
          }),
        )
      ).items,
    // Poll only while the latest run is queued or running.
    refetchInterval: (query) => (isActive(query.state.data?.[0]) ? POLL_MS : false),
  });

export function useDiscoveryRuns(workspaceId: string, connectionId: string) {
  return useQuery(discoveryRunsQueryOptions(workspaceId, connectionId));
}

export function useStartDiscovery(workspaceId: string, connectionId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () =>
      unwrap(
        api.POST("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/discoveries", {
          params: { path: { workspaceId, connectionId } },
        }),
      ),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: discoveryKeys.runs(workspaceId, connectionId) }),
  });
}
