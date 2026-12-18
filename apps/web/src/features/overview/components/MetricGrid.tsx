import { StatCard } from "@dbmind/ui";
import { Clock, Database, Gauge, HardDrive, ListTree, type LucideIcon, Plug, Rows3 } from "lucide-react";
import type { Metric, MetricKey } from "../api/overview";
import { describeMetric } from "../model/metrics";

const ICONS: Record<MetricKey, LucideIcon> = {
  DATABASE_SIZE: Database,
  INDEX_SIZE: HardDrive,
  INDEX_COUNT: ListTree,
  ESTIMATED_ROWS: Rows3,
  CONNECTIONS: Plug,
  CACHE_HIT_RATIO: Gauge,
  UPTIME: Clock,
};

type MetricGridProps = { metrics: readonly Metric[]; engine: "POSTGRESQL" | "MONGODB" };

/** Presentational: every metric as a card, in the order the API gives. */
export function MetricGrid({ metrics, engine }: MetricGridProps) {
  return (
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
      {metrics.map((metric) => {
        const { label, value, hint, missingLabel } = describeMetric(metric, engine);
        return (
          <StatCard
            key={metric.key}
            label={label}
            icon={ICONS[metric.key]}
            value={value}
            hint={hint}
            missingLabel={missingLabel}
          />
        );
      })}
    </div>
  );
}
