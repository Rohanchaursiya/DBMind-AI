import type { Schemas } from "@dbmind/api-client";
import { queryOptions, useQuery } from "@tanstack/react-query";
import { api, unwrap } from "@/shared/api/client";

export type DatabaseOverview = Schemas["DatabaseOverview"];
export type Metric = Schemas["Metric"];
export type MetricKey = Schemas["MetricKey"];

type Scope = { workspaceId: string; connectionId: string };

export const overviewKeys = {
  // Under the connection's key, so a finished discovery refreshes it (see ADR 0002).
  detail: ({ workspaceId, connectionId }: Scope) =>
    ["workspaces", workspaceId, "connections", connectionId, "overview"] as const,
};

export const databaseOverviewQueryOptions = (scope: Scope) =>
  queryOptions({
    queryKey: overviewKeys.detail(scope),
    queryFn: () =>
      unwrap(
        api.GET("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/overview", {
          params: { path: scope },
        }),
      ),
  });

export function useDatabaseOverview(scope: Scope) {
  return useQuery(databaseOverviewQueryOptions(scope));
}
