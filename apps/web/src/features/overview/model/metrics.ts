import { formatBytes, formatCompact, formatDuration } from "@/shared/lib/format";
import type { Metric, MetricKey } from "../api/overview";

type Engine = "POSTGRESQL" | "MONGODB";

export type MetricDisplay = {
  label: string;
  /** Absent when the metric has no value. */
  value?: string;
  /** Context for a value, or the reason there is none. */
  hint?: string;
  missingLabel: string;
};

const LABELS: Record<MetricKey, string> = {
  DATABASE_SIZE: "Database size",
  INDEX_SIZE: "Index size",
  INDEX_COUNT: "Indexes",
  ESTIMATED_ROWS: "Rows",
  CONNECTIONS: "Connections",
  CACHE_HIT_RATIO: "Cache hit ratio",
  UPTIME: "Server uptime",
};

const HINTS: Partial<Record<MetricKey, (engine: Engine) => string>> = {
  DATABASE_SIZE: () => "On disk, including indexes",
  ESTIMATED_ROWS: () => "Estimated from the database's statistics",
  CONNECTIONS: (engine) => (engine === "POSTGRESQL" ? "Sessions on this database" : "Sessions on the server"),
  CACHE_HIT_RATIO: () => "Reads served from memory",
};

/** How one metric reads on the page. A metric without a value says why, never "0". */
export function describeMetric(metric: Metric, engine: Engine, locale?: string): MetricDisplay {
  const label = metric.key === "ESTIMATED_ROWS" && engine === "MONGODB" ? "Documents" : LABELS[metric.key];
  const missingLabel = metric.status === "NOT_SUPPORTED" ? "Not supported" : "Not available";
  if (metric.status !== "AVAILABLE" || metric.value === undefined) {
    return { label, missingLabel, ...(metric.reason ? { hint: metric.reason } : {}) };
  }
  const hint = HINTS[metric.key]?.(engine);
  return { label, missingLabel, value: formatValue(metric, metric.value, locale), ...(hint ? { hint } : {}) };
}

function formatValue(metric: Metric, value: number, locale?: string): string {
  switch (metric.unit) {
    case "BYTES":
      return formatBytes(value) ?? "";
    case "RATIO":
      return new Intl.NumberFormat(locale, { style: "percent", maximumFractionDigits: 1 }).format(value);
    case "SECONDS":
      return formatDuration(value);
    case "COUNT":
      return metric.key === "ESTIMATED_ROWS"
        ? `≈ ${formatCompact(value, locale)}`
        : formatCompact(value, locale);
  }
}
