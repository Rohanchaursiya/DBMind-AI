import type { Schemas } from "@dbmind/api-client";
import { type QueryClient, queryOptions, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiError } from "@/shared/api/api-error";
import { api, unwrap } from "@/shared/api/client";

export type Workspace = Schemas["Workspace"];
export type WorkspaceRole = Schemas["WorkspaceRole"];

export const workspaceKeys = {
  all: ["workspaces"] as const,
  list: () => [...workspaceKeys.all, "list"] as const,
  detail: (id: string) => [...workspaceKeys.all, "detail", id] as const,
};

export const workspacesQueryOptions = () =>
  queryOptions({
    queryKey: workspaceKeys.list(),
    queryFn: async () => (await unwrap(api.GET("/api/v1/workspaces"))).items,
  });

export const workspaceQueryOptions = (workspaceId: string) =>
  queryOptions({
    queryKey: workspaceKeys.detail(workspaceId),
    queryFn: () => unwrap(api.GET("/api/v1/workspaces/{workspaceId}", { params: { path: { workspaceId } } })),
  });

export function fetchWorkspaces(queryClient: QueryClient): Promise<Workspace[]> {
  return queryClient.query({ ...workspacesQueryOptions(), staleTime: "static" });
}

/** The workspace, or null when it does not exist or the user is not a member (same answer by design). */
export async function fetchWorkspace(
  queryClient: QueryClient,
  workspaceId: string,
): Promise<Workspace | null> {
  try {
    return await queryClient.query({ ...workspaceQueryOptions(workspaceId), staleTime: "static" });
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return null;
    }
    throw error;
  }
}

export function useWorkspaces() {
  return useQuery(workspacesQueryOptions());
}

export function useWorkspace(workspaceId: string) {
  return useQuery(workspaceQueryOptions(workspaceId));
}

export function useCreateWorkspace() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (name: string) => unwrap(api.POST("/api/v1/workspaces", { body: { name } })),
    onSuccess: (workspace) => {
      queryClient.setQueryData(workspaceKeys.detail(workspace.id), workspace);
      void queryClient.invalidateQueries({ queryKey: workspaceKeys.list() });
    },
    meta: { handlesError: true },
  });
}

export function useRenameWorkspace(workspaceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (name: string) =>
      unwrap(
        api.PATCH("/api/v1/workspaces/{workspaceId}", { params: { path: { workspaceId } }, body: { name } }),
      ),
    onSuccess: (workspace) => {
      queryClient.setQueryData(workspaceKeys.detail(workspaceId), workspace);
      void queryClient.invalidateQueries({ queryKey: workspaceKeys.list() });
    },
    meta: { handlesError: true },
  });
}

export function useDeleteWorkspace(workspaceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () =>
      unwrap(api.DELETE("/api/v1/workspaces/{workspaceId}", { params: { path: { workspaceId } } })),
    onSuccess: async () => {
      queryClient.removeQueries({ queryKey: workspaceKeys.detail(workspaceId) });
      await queryClient.invalidateQueries({ queryKey: workspaceKeys.list() });
    },
  });
}

/** Whether the signed-in user may change the workspace's settings and connections (admin or owner). */
export function useCanManageWorkspace(workspaceId: string): boolean {
  const role = useWorkspace(workspaceId).data?.role;
  return role === "OWNER" || role === "ADMIN";
}

/** Whether the signed-in user may contribute (member or above): run tests and discoveries, not configure. */
export function useCanContribute(workspaceId: string): boolean {
  const role = useWorkspace(workspaceId).data?.role;
  return role !== undefined && role !== "VIEWER";
}
