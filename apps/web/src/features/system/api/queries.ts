import { queryOptions, useQuery } from "@tanstack/react-query";
import { api, unwrap } from "@/shared/api/client";

/** Query-key factory: every key for this feature starts with ["system"], so it can be invalidated as a group. */
export const systemKeys = {
  all: ["system"] as const,
  meta: () => [...systemKeys.all, "meta"] as const,
};

export const metaQueryOptions = () =>
  queryOptions({
    queryKey: systemKeys.meta(),
    queryFn: () => unwrap(api.GET("/api/v1/meta")),
    staleTime: Infinity, // changes only on deploy
  });

export function useMeta() {
  return useQuery(metaQueryOptions());
}
