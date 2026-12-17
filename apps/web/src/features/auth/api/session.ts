import type { Schemas } from "@dbmind/api-client";
import { type QueryClient, queryOptions, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiError } from "@/shared/api/api-error";
import { api, unwrap } from "@/shared/api/client";

export type CurrentUser = Schemas["CurrentUser"];

export const sessionKeys = {
  all: ["session"] as const,
  currentUser: () => [...sessionKeys.all, "current-user"] as const,
};

export const currentUserQueryOptions = () =>
  queryOptions({
    queryKey: sessionKeys.currentUser(),
    queryFn: () => unwrap(api.GET("/api/v1/me")),
    staleTime: 5 * 60_000,
    retry: false,
    meta: { allowAnonymous: true },
  });

/** The signed-in user, or null when there is no valid session. Other errors propagate. */
export async function fetchCurrentUser(queryClient: QueryClient): Promise<CurrentUser | null> {
  try {
    // Cached data when present (staleTime "static"), otherwise one fetch.
    return await queryClient.query({ ...currentUserQueryOptions(), staleTime: "static" });
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      return null;
    }
    throw error;
  }
}

export function useCurrentUser() {
  return useQuery(currentUserQueryOptions());
}

export function useLogin() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (credentials: { email: string; password: string }) =>
      unwrap(api.POST("/api/v1/auth/login", { body: credentials })),
    onSuccess: (user) => {
      // Nothing cached from a previous user may leak into this session.
      queryClient.clear();
      queryClient.setQueryData(sessionKeys.currentUser(), user);
    },
    meta: { handlesError: true },
  });
}

export function useLogout() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => unwrap(api.POST("/api/v1/auth/logout", {})),
    // Whatever the server says, forget everything cached for this user.
    onSettled: () => {
      queryClient.clear();
    },
  });
}
