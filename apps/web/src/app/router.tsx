import type { QueryClient } from "@tanstack/react-query";
import {
  createMemoryHistory,
  createRootRouteWithContext,
  createRoute,
  createRouter,
  type RouterHistory,
} from "@tanstack/react-router";
import { AppShell } from "./layout/AppShell";
import { navigationItems } from "./navigation";
import { ModulePlaceholderPage } from "./pages/ModulePlaceholderPage";
import { NotFoundPage } from "./pages/NotFoundPage";
import { RouteErrorPage } from "./pages/RouteErrorPage";

export type RouterContext = { queryClient: QueryClient };

const rootRoute = createRootRouteWithContext<RouterContext>()({
  component: AppShell,
  notFoundComponent: NotFoundPage,
  errorComponent: RouteErrorPage,
});

// Placeholder routes for modules not built yet. Each feature replaces its entry with real routes.
const placeholderRoutes = navigationItems.map((item) =>
  createRoute({
    getParentRoute: () => rootRoute,
    path: item.path,
    component: () => <ModulePlaceholderPage item={item} />,
  }),
);

const routeTree = rootRoute.addChildren(placeholderRoutes);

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
