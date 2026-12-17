import { createRoute, useNavigate } from "@tanstack/react-router";
import { WorkspaceSettingsPage } from "@/features/workspaces";
import { type ModuleRoutePath, navigationItem } from "../navigation";
import { ModulePlaceholderPage } from "../pages/ModulePlaceholderPage";
import { workspaceLayoutRoute } from "./root";

/** A module that is not built yet. Each feature replaces its placeholder with real routes. */
function placeholderRoute<const TPath extends string>(path: TPath, to: ModuleRoutePath) {
  const item = navigationItem(to);
  return createRoute({
    getParentRoute: () => workspaceLayoutRoute,
    path,
    component: () => <ModulePlaceholderPage item={item} />,
  });
}

export const settingsRoute = createRoute({
  getParentRoute: () => workspaceLayoutRoute,
  path: "settings",
  component: function SettingsRoute() {
    const { workspaceId } = settingsRoute.useParams();
    const navigate = useNavigate();
    return <WorkspaceSettingsPage workspaceId={workspaceId} onDeleted={() => void navigate({ to: "/" })} />;
  },
});

export const appRoutes = [
  placeholderRoute("/", "/w/$workspaceId"),
  placeholderRoute("schema", "/w/$workspaceId/schema"),
  placeholderRoute("usage", "/w/$workspaceId/usage"),
  placeholderRoute("users", "/w/$workspaceId/users"),
  placeholderRoute("assistant", "/w/$workspaceId/assistant"),
  placeholderRoute("performance", "/w/$workspaceId/performance"),
  placeholderRoute("health", "/w/$workspaceId/health"),
  placeholderRoute("docs", "/w/$workspaceId/docs"),
  placeholderRoute("connections", "/w/$workspaceId/connections"),
  placeholderRoute("alerts", "/w/$workspaceId/alerts"),
  placeholderRoute("team", "/w/$workspaceId/team"),
  settingsRoute,
];
