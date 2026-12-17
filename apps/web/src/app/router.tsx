import type { QueryClient } from "@tanstack/react-query";
import { createMemoryHistory, createRouter, type RouterHistory } from "@tanstack/react-router";
import { appRoutes } from "./routes/app-routes";
import { authRoutes } from "./routes/auth-routes";
import { authLayoutRoute, indexRoute, rootRoute, workspaceLayoutRoute } from "./routes/root";

export type { RouterContext } from "./routes/root";

const routeTree = rootRoute.addChildren([
  indexRoute,
  workspaceLayoutRoute.addChildren(appRoutes),
  authLayoutRoute.addChildren(authRoutes),
]);

export function createAppRouter(queryClient: QueryClient, history?: RouterHistory) {
  return createRouter({
    routeTree,
    context: { queryClient },
    defaultPreload: "intent",
    // Let TanStack Query own caching; the router only triggers loaders.
    defaultPreloadStaleTime: 0,
    ...(history ? { history } : {}),
  });
}

/** For tests: a router that starts at the given path without touching the browser URL. */
export function createTestRouter(queryClient: QueryClient, path = "/") {
  return createAppRouter(queryClient, createMemoryHistory({ initialEntries: [path] }));
}

declare module "@tanstack/react-router" {
  // Declaration merging requires `interface`.
  // eslint-disable-next-line @typescript-eslint/consistent-type-definitions
  interface Register {
    router: ReturnType<typeof createAppRouter>;
  }
}
