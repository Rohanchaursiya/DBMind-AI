import { createRoute } from "@tanstack/react-router";
import { navigationItems } from "../navigation";
import { ModulePlaceholderPage } from "../pages/ModulePlaceholderPage";
import { appLayoutRoute } from "./root";

// Placeholder routes for modules not built yet. Each feature replaces its entry with real routes.
export const appRoutes = navigationItems.map((item) =>
  createRoute({
    getParentRoute: () => appLayoutRoute,
    path: item.path,
    component: () => <ModulePlaceholderPage item={item} />,
  }),
);
