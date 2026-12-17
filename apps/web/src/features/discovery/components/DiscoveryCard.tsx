import { Alert, Button, Card, CardContent, CardDescription, CardHeader, CardTitle } from "@dbmind/ui";
import { RefreshCw } from "lucide-react";
import { formatRelativeTime } from "@/shared/lib/format";
import { type DiscoveryRun, isActive } from "../api/discovery";
import { DiscoveryStatusBadge } from "./DiscoveryStatusBadge";

type DiscoveryCardProps = {
  runs: readonly DiscoveryRun[];
  canStart: boolean;
  starting: boolean;
  onStart: () => void;
};

const TRIGGERS: Record<DiscoveryRun["trigger"], string> = {
  MANUAL: "Started by hand",
  CONNECTION_CREATED: "After the connection was added",
  CONNECTION_RECONFIGURED: "After the connection changed",
};

/** Presentational: the latest discovery run, a short history, and a way to start another. */
export function DiscoveryCard({ runs, canStart, starting, onStart }: DiscoveryCardProps) {
  const latest = runs[0];
  const running = isActive(latest);
  return (
    <Card>
      <CardHeader className="flex-row items-start justify-between">
        <div className="grid gap-1.5">
          <CardTitle>Schema discovery</CardTitle>
          <CardDescription>DBMind reads the structure (never the data) in the background.</CardDescription>
        </div>
        {canStart && (
          <Button variant="outline" size="sm" loading={starting} disabled={running} onClick={onStart}>
            <RefreshCw aria-hidden /> Rediscover
          </Button>
        )}
      </CardHeader>
      <CardContent className="grid gap-4">
        {!latest && <p className="text-sm text-muted-foreground">The structure has not been read yet.</p>}
        {latest && <LatestRun run={latest} />}
        {runs.length > 1 && (
          <ul className="grid gap-1 border-t pt-3 text-sm" aria-label="Earlier runs">
            {runs.slice(1).map((run) => (
              <li key={run.id} className="flex items-center justify-between gap-3">
                <span className="text-muted-foreground">{formatRelativeTime(run.queuedAt)}</span>
                <span className="flex items-center gap-2">
                  {run.status === "SUCCEEDED" &&
                    run.entityCount !== undefined &&
                    `${String(run.entityCount)} entities`}
                  <DiscoveryStatusBadge status={run.status} />
                </span>
              </li>
            ))}
          </ul>
        )}
      </CardContent>
    </Card>
  );
}

function LatestRun({ run }: { run: DiscoveryRun }) {
  return (
    <div className="grid gap-2">
      <div className="flex items-center gap-2">
        <DiscoveryStatusBadge status={run.status} />
        <span className="text-sm text-muted-foreground">
          {TRIGGERS[run.trigger]} · {formatRelativeTime(run.finishedAt ?? run.startedAt ?? run.queuedAt)}
        </span>
      </div>
      {run.status === "SUCCEEDED" && (
        <p className="text-sm">
          Found <strong>{run.entityCount}</strong> tables, views and collections.{" "}
          {run.changed
            ? "The structure changed since the previous run."
            : "Nothing changed since the previous run."}
        </p>
      )}
      {run.status === "FAILED" && (
        <Alert tone="danger" title="Discovery failed">
          {run.error}
        </Alert>
      )}
    </div>
  );
}
