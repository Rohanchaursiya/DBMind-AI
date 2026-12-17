import { Button } from "@dbmind/ui";
import { createRoute, Link, useNavigate } from "@tanstack/react-router";
import { Plus } from "lucide-react";
import { ConnectionsPage, EditConnectionPage, NewConnectionPage } from "@/features/connections";
import { ConnectionDiscovery } from "@/features/discovery";
import { useCanContribute, useCanManageWorkspace, WorkspaceSettingsPage } from "@/features/workspaces";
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

export const connectionsRoute = createRoute({
  getParentRoute: () => workspaceLayoutRoute,
  path: "connections",
  component: function ConnectionsRoute() {
    const { workspaceId } = connectionsRoute.useParams();
    const canManage = useCanManageWorkspace(workspaceId);
    return (
      <ConnectionsPage
        workspaceId={workspaceId}
        addAction={
          canManage && (
            <Button asChild>
              <Link to="/w/$workspaceId/connections/new" params={{ workspaceId }}>
                <Plus aria-hidden /> Add connection
              </Link>
            </Button>
          )
        }
        renderName={(connection) => (
          <Link
            to="/w/$workspaceId/connections/$connectionId"
            params={{ workspaceId, connectionId: connection.id }}
            className="hover:underline"
          >
            {connection.name}
          </Link>
        )}
      />
    );
  },
});

export const newConnectionRoute = createRoute({
  getParentRoute: () => workspaceLayoutRoute,
  path: "connections/new",
  component: function NewConnectionRoute() {
    const { workspaceId } = newConnectionRoute.useParams();
    const navigate = useNavigate();
    const toList = () => void navigate({ to: "/w/$workspaceId/connections", params: { workspaceId } });
    return (
      <NewConnectionPage
        workspaceId={workspaceId}
        onCancel={toList}
        onCreated={(connectionId) =>
          void navigate({
            to: "/w/$workspaceId/connections",
            params: { workspaceId },
            search: { db: connectionId },
          })
        }
      />
    );
  },
});

export const editConnectionRoute = createRoute({
  getParentRoute: () => workspaceLayoutRoute,
  path: "connections/$connectionId",
  component: function EditConnectionRoute() {
    const { workspaceId, connectionId } = editConnectionRoute.useParams();
    const navigate = useNavigate();
    const canContribute = useCanContribute(workspaceId);
    return (
      <EditConnectionPage
        workspaceId={workspaceId}
        connectionId={connectionId}
        canManage={useCanManageWorkspace(workspaceId)}
        onDone={() => void navigate({ to: "/w/$workspaceId/connections", params: { workspaceId } })}
      >
        <ConnectionDiscovery workspaceId={workspaceId} connectionId={connectionId} canStart={canContribute} />
      </EditConnectionPage>
    );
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
  connectionsRoute,
  newConnectionRoute,
  editConnectionRoute,
  placeholderRoute("alerts", "/w/$workspaceId/alerts"),
  placeholderRoute("team", "/w/$workspaceId/team"),
  settingsRoute,
];
