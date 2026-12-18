import type { Schemas } from "@dbmind/api-client";
import { queryOptions, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useRef } from "react";
import { api, unwrap } from "@/shared/api/client";

export type DiscoveryRun = Schemas["DiscoveryRun"];

const ACTIVE: ReadonlySet<DiscoveryRun["status"]> = new Set(["QUEUED", "RUNNING"]);
export const isActive = (run: DiscoveryRun | undefined) => run !== undefined && ACTIVE.has(run.status);

/** How often to refresh while a run is in progress. */
const POLL_MS = 2000;

/** By convention, every query about one connection's database lives under this key. */
const connectionScope = (workspaceId: string, connectionId: string) =>
  ["workspaces", workspaceId, "connections", connectionId] as const;

export const discoveryKeys = {
  runs: (workspaceId: string, connectionId: string) =>
    [...connectionScope(workspaceId, connectionId), "discoveries"] as const,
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
  const query = useQuery(discoveryRunsQueryOptions(workspaceId, connectionId));
  useRefreshWhenFinished(workspaceId, connectionId, query.data?.[0]);
  return query;
}

/**
 * When a run we watched in progress succeeds, everything read from the database's structure (schema,
 * diagram, changes...) may be out of date: mark it stale so it is fetched again when next shown.
 * This feature does not know those queries, only that they live under the connection's key.
 */
function useRefreshWhenFinished(workspaceId: string, connectionId: string, latest: DiscoveryRun | undefined) {
  const queryClient = useQueryClient();
  const watchedActive = useRef(false);
  useEffect(() => {
    if (watchedActive.current && latest?.status === "SUCCEEDED") {
      void queryClient.invalidateQueries({
        queryKey: connectionScope(workspaceId, connectionId),
        predicate: (query) => query.queryKey[4] !== "discoveries",
      });
    }
    watchedActive.current = isActive(latest);
  }, [latest, queryClient, workspaceId, connectionId]);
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
