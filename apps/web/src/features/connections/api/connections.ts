import type { Schemas } from "@dbmind/api-client";
import { queryOptions, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, unwrap } from "@/shared/api/client";

export type Connection = Schemas["Connection"];
export type ConnectionInput = Schemas["ConnectionInput"];
export type Environment = Schemas["Environment"];
export type DatabaseType = Schemas["DatabaseType"];
export type ConnectionTestResult = Schemas["ConnectionTestResult"];
export type Capability = Schemas["Capability"];
export type ConnectionTestRequest = Schemas["ConnectionTestRequest"];

export const connectionKeys = {
  all: (workspaceId: string) => ["workspaces", workspaceId, "connections"] as const,
  list: (workspaceId: string) => [...connectionKeys.all(workspaceId), "list"] as const,
  detail: (workspaceId: string, connectionId: string) =>
    [...connectionKeys.all(workspaceId), "detail", connectionId] as const,
};

export const connectionsQueryOptions = (workspaceId: string) =>
  queryOptions({
    queryKey: connectionKeys.list(workspaceId),
    queryFn: async () =>
      (
        await unwrap(
          api.GET("/api/v1/workspaces/{workspaceId}/connections", { params: { path: { workspaceId } } }),
        )
      ).items,
  });

export const connectionQueryOptions = (workspaceId: string, connectionId: string) =>
  queryOptions({
    queryKey: connectionKeys.detail(workspaceId, connectionId),
    queryFn: () =>
      unwrap(
        api.GET("/api/v1/workspaces/{workspaceId}/connections/{connectionId}", {
          params: { path: { workspaceId, connectionId } },
        }),
      ),
  });

export function useConnections(workspaceId: string) {
  return useQuery(connectionsQueryOptions(workspaceId));
}

export function useConnection(workspaceId: string, connectionId: string) {
  return useQuery(connectionQueryOptions(workspaceId, connectionId));
}

export function useCreateConnection(workspaceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: ConnectionInput) =>
      unwrap(
        api.POST("/api/v1/workspaces/{workspaceId}/connections", { params: { path: { workspaceId } }, body }),
      ),
    onSuccess: (connection) => {
      queryClient.setQueryData(connectionKeys.detail(workspaceId, connection.id), connection);
      void queryClient.invalidateQueries({ queryKey: connectionKeys.list(workspaceId) });
    },
    meta: { handlesError: true },
  });
}

export function useUpdateConnection(workspaceId: string, connectionId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: ConnectionInput) =>
      unwrap(
        api.PUT("/api/v1/workspaces/{workspaceId}/connections/{connectionId}", {
          params: { path: { workspaceId, connectionId } },
          body,
        }),
      ),
    onSuccess: (connection) => {
      queryClient.setQueryData(connectionKeys.detail(workspaceId, connectionId), connection);
      void queryClient.invalidateQueries({ queryKey: connectionKeys.list(workspaceId) });
    },
    meta: { handlesError: true },
  });
}

export function useDeleteConnection(workspaceId: string, connectionId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () =>
      unwrap(
        api.DELETE("/api/v1/workspaces/{workspaceId}/connections/{connectionId}", {
          params: { path: { workspaceId, connectionId } },
        }),
      ),
    onSuccess: async () => {
      queryClient.removeQueries({ queryKey: connectionKeys.detail(workspaceId, connectionId) });
      await queryClient.invalidateQueries({ queryKey: connectionKeys.list(workspaceId) });
    },
  });
}

/** Tries form settings before saving. Failures to connect come back as a result, not an error. */
export function useTestConnectionSettings(workspaceId: string) {
  return useMutation({
    mutationFn: (body: ConnectionTestRequest) =>
      unwrap(
        api.POST("/api/v1/workspaces/{workspaceId}/connections/test", {
          params: { path: { workspaceId } },
          body,
        }),
      ),
    meta: { handlesError: true },
  });
}

/** Tests a saved connection; the server stores the result, so the connection is refreshed afterwards. */
export function useTestSavedConnection(workspaceId: string, connectionId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () =>
      unwrap(
        api.POST("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/test", {
          params: { path: { workspaceId, connectionId } },
        }),
      ),
    onSettled: () => queryClient.invalidateQueries({ queryKey: connectionKeys.all(workspaceId) }),
  });
}
