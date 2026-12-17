import type { QueryClient } from "@tanstack/react-query";
import { createRootRouteWithContext, createRoute, Outlet } from "@tanstack/react-router";
import { AppShell } from "../layout/AppShell";
import { AuthLayout } from "../layout/AuthLayout";
import { NotFoundPage } from "../pages/NotFoundPage";
import { RouteErrorPage } from "../pages/RouteErrorPage";
import { openPreferredWorkspace, requireWorkspace } from "./guards";

export type RouterContext = { queryClient: QueryClient };

export const rootRoute = createRootRouteWithContext<RouterContext>()({
  component: Outlet,
  notFoundComponent: NotFoundPage,
  errorComponent: RouteErrorPage,
});

/** "/" has no page of its own: it sends the user to a workspace. */
export const indexRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: "/",
  beforeLoad: (args) => openPreferredWorkspace(args),
});

/** Everything inside a workspace (sidebar + top bar). The workspace id is part of every URL. */
export const workspaceLayoutRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: "/w/$workspaceId",
  beforeLoad: (args) => requireWorkspace(args),
  component: AppShell,
});

/** Pathless layout for account and onboarding screens (no sidebar). */
export const authLayoutRoute = createRoute({
  getParentRoute: () => rootRoute,
  id: "auth",
  component: AuthLayout,
});
