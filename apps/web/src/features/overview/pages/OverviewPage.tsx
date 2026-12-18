import { Alert, EmptyState, ErrorState, PageHeader, Skeleton } from "@dbmind/ui";
import { Cable, Database, GitCompareArrows, LayoutDashboard, Network } from "lucide-react";
import type { ReactNode } from "react";
import {
  ConnectionStatusBadge,
  DATABASE_LABELS,
  EnvironmentBadge,
  useConnection,
} from "@/features/connections";
import { DiscoveryStatusBadge, isDiscoveryActive, useDiscoveryRuns } from "@/features/discovery";
import { useSchemaSummary } from "@/features/schema-explorer";
import { errorMessage } from "@/shared/api/error-messages";
import { formatRelativeTime, pluralize } from "@/shared/lib/format";
import { useDatabaseOverview } from "../api/overview";
import { ActivityPreview } from "../components/ActivityPreview";
import { MetricGrid } from "../components/MetricGrid";
import { Fact, SummaryCard } from "../components/SummaryCard";

/** Links to the pages with the details; the app knows its routes, this feature does not. */
export type OverviewLinks = { schema: ReactNode; changes: ReactNode; connection: ReactNode };

type OverviewPageProps = {
  workspaceId: string;
  /** The database selected in the top bar. */
  connectionId?: string | undefined;
  links?: OverviewLinks | undefined;
  /** The setup guide, shown above everything while setup is incomplete (supplied by the app). */
  getStarted?: ReactNode;
};

const DESCRIPTION = "A consolidated overview of the selected database.";

export function OverviewPage({ workspaceId, connectionId, links, getStarted }: OverviewPageProps) {
  if (!connectionId) {
    return (
      <div className="mx-auto grid max-w-6xl gap-6">
        <PageHeader title="Overview" description={DESCRIPTION} icon={LayoutDashboard} />
        {getStarted}
        <EmptyState
          icon={Database}
          title="Choose a database"
          description="Select a database in the top bar to see its size, structure and health."
        />
      </div>
    );
  }
  return (
    <DatabaseOverview
      workspaceId={workspaceId}
      connectionId={connectionId}
      links={links}
      getStarted={getStarted}
    />
  );
}

function DatabaseOverview({
  workspaceId,
  connectionId,
  links,
  getStarted,
}: {
  workspaceId: string;
  connectionId: string;
  links?: OverviewLinks | undefined;
  getStarted?: ReactNode;
}) {
  const scope = { workspaceId, connectionId };
  const connection = useConnection(workspaceId, connectionId);
  const overview = useDatabaseOverview(scope);
  const schema = useSchemaSummary(scope);
  const runs = useDiscoveryRuns(workspaceId, connectionId);

  if (connection.isError) {
    return (
      <div className="mx-auto grid max-w-6xl gap-6">
        <PageHeader title="Overview" description={DESCRIPTION} icon={LayoutDashboard} />
        <ErrorState description={errorMessage(connection.error)} onRetry={() => void connection.refetch()} />
      </div>
    );
  }

  const db = connection.data;
  const latestRun = runs.data?.[0];
  const snapshot = schema.data?.snapshot;
  const changes = schema.data?.recentChanges;

  return (
    <div className="mx-auto grid max-w-6xl gap-6">
      <PageHeader
        title="Overview"
        description={
          db
            ? [db.name, `${DATABASE_LABELS[db.type]}${db.serverVersion ? ` ${db.serverVersion}` : ""}`].join(
                " · ",
              )
            : DESCRIPTION
        }
        icon={Database}
        meta={
          db && (
            <>
              <EnvironmentBadge environment={db.environment} />
              <ConnectionStatusBadge status={db.status} />
            </>
          )
        }
      />

      {getStarted}

      {latestRun && isDiscoveryActive(latestRun) && (
        <Alert tone="info" title="Discovery in progress">
          Figures update when it finishes.
        </Alert>
      )}

      <section aria-labelledby="overview-metrics" className="grid gap-3">
        <div className="flex items-baseline justify-between gap-3">
          <h2 id="overview-metrics" className="text-base font-semibold tracking-tight">
            Database
          </h2>
          {overview.data?.collectedAt && (
            <p className="text-sm text-muted-foreground">
              Measured {formatRelativeTime(overview.data.collectedAt)}
            </p>
          )}
        </div>
        {overview.isError ? (
          <ErrorState description={errorMessage(overview.error)} onRetry={() => void overview.refetch()} />
        ) : overview.data && db ? (
          <MetricGrid metrics={overview.data.metrics} engine={db.type} />
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {Array.from({ length: 4 }, (_, i) => (
              <Skeleton key={i} className="h-28" />
            ))}
          </div>
        )}
      </section>

      <div className="grid gap-4 lg:grid-cols-3">
        <SummaryCard
          title="Structure"
          icon={Network}
          description={
            snapshot ? `Discovered ${formatRelativeTime(snapshot.discoveredAt)}` : "Not discovered yet"
          }
          action={links?.schema}
        >
          {schema.isPending ? (
            <Skeleton className="h-12" />
          ) : snapshot ? (
            <dl className="grid gap-2">
              <Fact label="Tables, views and collections">{snapshot.entityCount}</Fact>
              <Fact label="Relationships">{snapshot.relationshipCount}</Fact>
            </dl>
          ) : (
            <p className="text-muted-foreground">The structure appears after the first discovery.</p>
          )}
        </SummaryCard>

        <SummaryCard
          title="Schema changes"
          icon={GitCompareArrows}
          description="Last 7 days"
          action={links?.changes}
        >
          {changes ? (
            <dl className="grid gap-2">
              <Fact label="Changes">{changes.total}</Fact>
              <Fact label="Breaking">
                <span className={changes.breaking > 0 ? "text-destructive" : undefined}>
                  {changes.breaking}
                </span>
              </Fact>
            </dl>
          ) : (
            <Skeleton className="h-12" />
          )}
        </SummaryCard>

        <SummaryCard
          title="Connection"
          icon={Cable}
          description={
            db?.lastCheckedAt ? `Tested ${formatRelativeTime(db.lastCheckedAt)}` : "Not tested yet"
          }
          action={links?.connection}
        >
          {db ? (
            <dl className="grid gap-2">
              <Fact label="Status">
                <ConnectionStatusBadge status={db.status} />
              </Fact>
              <Fact label="Last discovery">
                {latestRun ? <DiscoveryStatusBadge status={latestRun.status} /> : "None yet"}
              </Fact>
              {latestRun?.status === "FAILED" && latestRun.error && (
                <p className="text-xs text-destructive">{latestRun.error}</p>
              )}
              {db.status === "FAILED" && db.lastError && (
                <p className="text-xs text-destructive">{db.lastError}</p>
              )}
              {latestRun?.status === "SUCCEEDED" && latestRun.entityCount !== undefined && (
                <p className="text-xs text-muted-foreground">
                  Found {pluralize(latestRun.entityCount, "entity", "entities")}
                </p>
              )}
            </dl>
          ) : (
            <Skeleton className="h-12" />
          )}
        </SummaryCard>
      </div>

      <ActivityPreview />
    </div>
  );
}
