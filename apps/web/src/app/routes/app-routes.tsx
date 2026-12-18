import { Button, Skeleton } from "@dbmind/ui";
import { createRoute, Link, useNavigate } from "@tanstack/react-router";
import { Plus } from "lucide-react";
import { Suspense } from "react";
import { z } from "zod";
import { ConnectionsPage, EditConnectionPage, NewConnectionPage } from "@/features/connections";
import { useConnections } from "@/features/connections";
import { ConnectionDiscovery } from "@/features/discovery";
import { GetStarted } from "@/features/onboarding";
import { OverviewPage } from "@/features/overview";
import { SchemaExplorerPage } from "@/features/schema-explorer";
import { useCanContribute, useCanManageWorkspace, WorkspaceSettingsPage } from "@/features/workspaces";
import { type ModuleRoutePath, navigationItem } from "../navigation";
import { ModulePlaceholderPage } from "../pages/ModulePlaceholderPage";
import { workspaceLayoutRoute } from "./root";

/** Keeps the database selected in the top bar, and nothing else, when moving to another page. */
const keepDatabase = (prev: { db?: string | undefined }) => (prev.db ? { db: prev.db } : {});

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
              <Link to="/w/$workspaceId/connections/new" params={{ workspaceId }} search={keepDatabase}>
                <Plus aria-hidden /> Add connection
              </Link>
            </Button>
          )
        }
        renderName={(connection) => (
          <Link
            to="/w/$workspaceId/connections/$connectionId"
            params={{ workspaceId, connectionId: connection.id }}
            // Opening a connection selects its database, so the other modules show it next.
            search={{ db: connection.id }}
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
    const toList = () =>
      void navigate({ to: "/w/$workspaceId/connections", params: { workspaceId }, search: keepDatabase });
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
        onDone={() =>
          void navigate({ to: "/w/$workspaceId/connections", params: { workspaceId }, search: keepDatabase })
        }
        // A deleted database can no longer be the selected one.
        onDeleted={() => void navigate({ to: "/w/$workspaceId/connections", params: { workspaceId } })}
      >
        <ConnectionDiscovery workspaceId={workspaceId} connectionId={connectionId} canStart={canContribute} />
      </EditConnectionPage>
    );
  },
});

export const overviewRoute = createRoute({
  getParentRoute: () => workspaceLayoutRoute,
  path: "/",
  component: function OverviewRoute() {
    const { workspaceId } = overviewRoute.useParams();
    const { db } = overviewRoute.useSearch();
    return (
      <OverviewPage
        workspaceId={workspaceId}
        connectionId={db}
        getStarted={
          <GetStarted
            workspaceId={workspaceId}
            connectionId={db}
            actions={(subject) => ({
              connect: (
                <Button asChild size="sm">
                  <Link to="/w/$workspaceId/connections/new" params={{ workspaceId }} search={keepDatabase}>
                    Add a connection
                  </Link>
                </Button>
              ),
              ...(subject && {
                test: (
                  <Button asChild size="sm">
                    <Link
                      to="/w/$workspaceId/connections/$connectionId"
                      params={{ workspaceId, connectionId: subject }}
                      search={{ db: subject }}
                    >
                      Test it
                    </Link>
                  </Button>
                ),
                discover: (
                  <Button asChild size="sm" variant="outline">
                    <Link
                      to="/w/$workspaceId/connections/$connectionId"
                      params={{ workspaceId, connectionId: subject }}
                      search={{ db: subject }}
                    >
                      See progress
                    </Link>
                  </Button>
                ),
                explore: (
                  <Button asChild size="sm">
                    <Link to="/w/$workspaceId/schema" params={{ workspaceId }} search={{ db: subject }}>
                      Start exploring
                    </Link>
                  </Button>
                ),
              }),
            })}
          />
        }
        links={
          db
            ? {
                schema: (
                  <Button asChild variant="outline" size="sm">
                    <Link to="/w/$workspaceId/schema" params={{ workspaceId }} search={{ db }}>
                      Explore the schema
                    </Link>
                  </Button>
                ),
                changes: (
                  <Button asChild variant="outline" size="sm">
                    <Link
                      to="/w/$workspaceId/schema"
                      params={{ workspaceId }}
                      search={{ db, view: "changes" }}
                    >
                      See all changes
                    </Link>
                  </Button>
                ),
                connection: (
                  <Button asChild variant="outline" size="sm">
                    <Link
                      to="/w/$workspaceId/connections/$connectionId"
                      params={{ workspaceId, connectionId: db }}
                      search={{ db }}
                    >
                      Open the connection
                    </Link>
                  </Button>
                ),
              }
            : undefined
        }
      />
    );
  },
});

export const schemaRoute = createRoute({
  getParentRoute: () => workspaceLayoutRoute,
  path: "schema",
  // The selected entity is part of the URL, so a link can point at one table.
  validateSearch: z.object({
    entity: z.string().optional(),
    view: z.enum(["diagram", "changes"]).optional(),
  }),
  component: function SchemaRoute() {
    const { workspaceId } = schemaRoute.useParams();
    const { db, entity, view } = schemaRoute.useSearch();
    const navigate = useNavigate();
    const connection = useConnections(workspaceId).data?.find((candidate) => candidate.id === db);
    return (
      <Suspense fallback={<Skeleton className="h-96" />}>
        <SchemaExplorerPage
          workspaceId={workspaceId}
          connectionId={db}
          connectionName={connection?.name}
          selectedEntityId={entity}
          onSelectEntity={(id) =>
            void navigate({ to: ".", search: (prev) => ({ ...prev, entity: id }), replace: true })
          }
          view={view}
          onViewChange={(nextView, entityId) =>
            void navigate({
              to: ".",
              search: (prev) => ({
                ...prev,
                view: nextView === "diagram" ? undefined : nextView,
                ...(entityId ? { entity: entityId } : {}),
              }),
            })
          }
          discoverAction={
            db && (
              <Button asChild variant="outline">
                <Link
                  to="/w/$workspaceId/connections/$connectionId"
                  params={{ workspaceId, connectionId: db }}
                >
                  Open the connection
                </Link>
              </Button>
            )
          }
        />
      </Suspense>
    );
  },
});

export const appRoutes = [
  overviewRoute,
  schemaRoute,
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
