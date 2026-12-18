import { Badge, Button, cn, EmptyState, Select } from "@dbmind/ui";
import { History, Minus, Pencil, Plus } from "lucide-react";
import { formatRelativeTime, pluralize } from "@/shared/lib/format";
import type { SchemaChange } from "../api/schema";
import { type ChangeKind, describeChange, groupBySnapshot } from "../model/changes";

export type ChangeRange = "7d" | "30d" | "all";

type ChangeTimelineProps = {
  changes: readonly SchemaChange[];
  range: ChangeRange;
  hasMore: boolean;
  loadingMore: boolean;
  onRangeChange: (range: ChangeRange) => void;
  onLoadMore: () => void;
  onOpenEntity: (entityId: string) => void;
};

const ICONS: Record<ChangeKind, typeof Plus> = { added: Plus, removed: Minus, changed: Pencil };
const TONES: Record<ChangeKind, string> = {
  added: "bg-success/10 text-success",
  removed: "bg-destructive/10 text-destructive",
  changed: "bg-info/10 text-info",
};

const dateTime = new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" });

/** Presentational: schema changes, grouped by the discovery that found them, newest first. */
export function ChangeTimeline({
  changes,
  range,
  hasMore,
  loadingMore,
  onRangeChange,
  onLoadMore,
  onOpenEntity,
}: ChangeTimelineProps) {
  const groups = groupBySnapshot(changes);
  return (
    <div className="grid gap-4">
      <div className="flex items-center justify-between gap-3">
        <p className="text-sm text-muted-foreground">
          Each discovery is compared with the previous one. Breaking changes can make existing queries fail.
        </p>
        <Select
          aria-label="Time range"
          className="w-40"
          value={range}
          onChange={(event) => {
            onRangeChange(event.target.value as ChangeRange);
          }}
        >
          <option value="7d">Last 7 days</option>
          <option value="30d">Last 30 days</option>
          <option value="all">All time</option>
        </Select>
      </div>

      {groups.length === 0 && (
        <EmptyState
          icon={History}
          title="No changes"
          description="Changes appear here when a discovery finds the structure different from the previous one."
        />
      )}

      <div className="relative ml-1.5 grid gap-4 border-l-2 pl-6">
        {groups.map((group) => {
          const breaking = group.changes.filter((change) => change.breaking).length;
          return (
            <section
              key={group.snapshotId}
              aria-label={`Changes found ${dateTime.format(new Date(group.detectedAt))}`}
              className="relative rounded-xl border bg-surface shadow-sm"
            >
              <span
                aria-hidden
                className="absolute top-3.5 -left-[33px] size-3.5 rounded-full bg-brand-gradient ring-4 ring-background"
              />
              <header className="flex flex-wrap items-center gap-2 border-b px-4 py-2.5 text-sm">
                <span className="font-medium">{dateTime.format(new Date(group.detectedAt))}</span>
                <span className="text-muted-foreground">({formatRelativeTime(group.detectedAt)})</span>
                <span className="ml-auto text-muted-foreground">
                  {pluralize(group.changes.length, "change")}
                </span>
                {breaking > 0 && <Badge tone="danger">{pluralize(breaking, "breaking change")}</Badge>}
              </header>
              <ul className="divide-y">
                {group.changes.map((change) => {
                  const { kind, summary, detail } = describeChange(change);
                  const Icon = ICONS[kind];
                  return (
                    <li key={change.id} className="flex items-start gap-3 px-4 py-2 text-sm">
                      <span
                        aria-label={kind}
                        className={cn(
                          "mt-0.5 flex size-5 shrink-0 items-center justify-center rounded-full",
                          TONES[kind],
                        )}
                      >
                        <Icon aria-hidden className="size-3" />
                      </span>
                      <div className="grid min-w-0 flex-1 gap-0.5">
                        <p>
                          {change.entityId ? (
                            <button
                              type="button"
                              className="font-medium text-primary hover:underline"
                              onClick={() => {
                                if (change.entityId) onOpenEntity(change.entityId);
                              }}
                            >
                              {change.entity}
                            </button>
                          ) : (
                            <span className="font-medium">{change.entity}</span>
                          )}
                          <span className="text-muted-foreground"> · {summary}</span>
                        </p>
                        {detail && (
                          <p className="truncate font-mono text-xs text-muted-foreground">{detail}</p>
                        )}
                      </div>
                      {change.breaking && <Badge tone="danger">breaking</Badge>}
                    </li>
                  );
                })}
              </ul>
            </section>
          );
        })}
      </div>

      {hasMore && (
        <Button variant="outline" loading={loadingMore} onClick={onLoadMore}>
          Load older changes
        </Button>
      )}
    </div>
  );
}
