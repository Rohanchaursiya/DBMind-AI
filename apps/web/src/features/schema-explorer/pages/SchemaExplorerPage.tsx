import "@xyflow/react/dist/style.css";
import { Alert, EmptyState, ErrorState, PageHeader, Skeleton } from "@dbmind/ui";
import { Database, Network } from "lucide-react";
import { type ReactNode, useState } from "react";
import { errorMessage } from "@/shared/api/error-messages";
import { useDebouncedValue } from "@/shared/hooks/useDebouncedValue";
import { formatRelativeTime, pluralize } from "@/shared/lib/format";
import {
  type EntityKind,
  useSchemaEntities,
  useSchemaEntity,
  useSchemaGraph,
  useSchemaSummary,
} from "../api/schema";
import { EntityDetails } from "../components/EntityDetails";
import { EntityList } from "../components/EntityList";
import { ExportMenu } from "../components/ExportMenu";
import { SchemaDiagram } from "../components/SchemaDiagram";

type SchemaExplorerPageProps = {
  workspaceId: string;
  /** The database chosen in the top bar; nothing to show without one. */
  connectionId?: string | undefined;
  connectionName?: string | undefined;
  selectedEntityId?: string | undefined;
  onSelectEntity: (entityId: string | undefined) => void;
  /** Where to go to start a discovery (the connection's page). */
  discoverAction?: ReactNode;
};

export function SchemaExplorerPage(props: SchemaExplorerPageProps) {
  if (!props.connectionId) {
    return (
      <div className="grid gap-6">
        <PageHeader title="Schema Explorer" description="Explore tables, collections and how they relate." />
        <EmptyState
          icon={Database}
          title="Choose a database"
          description="Select a database in the top bar to explore its structure."
        />
      </div>
    );
  }
  return <Explorer {...props} connectionId={props.connectionId} />;
}

function Explorer({
  workspaceId,
  connectionId,
  connectionName,
  selectedEntityId,
  onSelectEntity,
  discoverAction,
}: SchemaExplorerPageProps & { connectionId: string }) {
  const scope = { workspaceId, connectionId };
  const summary = useSchemaSummary(scope);
  const snapshot = summary.data?.snapshot;
  const graph = useSchemaGraph(scope, snapshot !== undefined);

  const [search, setSearch] = useState("");
  const [kind, setKind] = useState<EntityKind>();
  const entities = useSchemaEntities(scope, useDebouncedValue(search), kind);

  if (summary.isPending) {
    return <Skeleton className="h-96" />;
  }
  if (summary.isError) {
    return <ErrorState description={errorMessage(summary.error)} onRetry={() => void summary.refetch()} />;
  }
  if (!snapshot) {
    return (
      <div className="grid gap-6">
        <PageHeader title="Schema Explorer" description={connectionName} />
        <EmptyState
          icon={Network}
          title="Not discovered yet"
          description="DBMind has not read this database's structure yet. Discovery runs automatically when a connection is added, or start it from the connection."
          action={discoverAction}
        />
      </div>
    );
  }

  return (
    <div className="flex h-full min-h-[36rem] flex-col gap-4">
      <PageHeader
        title="Schema Explorer"
        description={`${connectionName ?? "Database"} · ${pluralize(snapshot.entityCount, "entity", "entities")}, ${pluralize(snapshot.relationshipCount, "relationship")} · discovered ${formatRelativeTime(snapshot.discoveredAt)}`}
      />
      {(snapshot.truncated || graph.data?.truncated) && (
        <Alert tone="warning" title="This database is very large">
          {graph.data?.truncated
            ? "The diagram shows the first 1,000 entities; use the list to find the others."
            : "Discovery read the first 10,000 entities; some are missing."}
        </Alert>
      )}
      <div className="grid min-h-0 flex-1 gap-4 lg:grid-cols-[16rem_1fr] xl:grid-cols-[16rem_1fr_22rem]">
        <EntityList
          entities={entities.data?.pages.flatMap((page) => page.items)}
          search={search}
          kind={kind}
          selectedId={selectedEntityId}
          hasMore={entities.hasNextPage}
          loadingMore={entities.isFetchingNextPage}
          onSearchChange={setSearch}
          onKindChange={setKind}
          onSelect={onSelectEntity}
          onLoadMore={() => void entities.fetchNextPage()}
        />
        <div className="min-h-[28rem] overflow-hidden rounded-lg border bg-background">
          {graph.data ? (
            <SchemaDiagram
              graph={graph.data}
              selectedId={selectedEntityId}
              onSelect={onSelectEntity}
              toolbar={<ExportMenu fileName={`${connectionName ?? "schema"}-diagram`} />}
            />
          ) : (
            <Skeleton className="size-full" />
          )}
        </div>
        {selectedEntityId && (
          <aside className="min-h-0 overflow-y-auto rounded-lg border bg-surface p-4 lg:col-span-2 xl:col-span-1">
            <SelectedEntity
              scope={scope}
              entityId={selectedEntityId}
              onSelect={onSelectEntity}
              onClose={() => {
                onSelectEntity(undefined);
              }}
            />
          </aside>
        )}
      </div>
    </div>
  );
}

type SelectedEntityProps = {
  scope: { workspaceId: string; connectionId: string };
  entityId: string;
  onSelect: (entityId: string) => void;
  onClose: () => void;
};

function SelectedEntity({ scope, entityId, onSelect, onClose }: SelectedEntityProps) {
  const entity = useSchemaEntity(scope, entityId);
  if (entity.isPending) return <Skeleton className="h-64" />;
  if (entity.isError) {
    return <ErrorState description={errorMessage(entity.error)} onRetry={() => void entity.refetch()} />;
  }
  return <EntityDetails entity={entity.data} onSelect={onSelect} onClose={onClose} />;
}
