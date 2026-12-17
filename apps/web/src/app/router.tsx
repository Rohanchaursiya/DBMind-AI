import { createRootRoute, createRoute, createRouter } from "@tanstack/react-router";
import { AppShell } from "../components/AppShell";
import { ModulePlaceholder } from "../pages/ModulePlaceholder";
import { allModules } from "./modules";

const rootRoute = createRootRoute({ component: AppShell });

const moduleRoutes = allModules.map((module) =>
  createRoute({
    getParentRoute: () => rootRoute,
    path: module.path,
    component: () => <ModulePlaceholder module={module} />,
  }),
);

export const router = createRouter({
  routeTree: rootRoute.addChildren(moduleRoutes),
  defaultPreload: "intent",
});

declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
