import type { EntityKind } from "../api/schema";

export const KIND_LABELS: Record<EntityKind, string> = {
  TABLE: "Table",
  PARTITIONED_TABLE: "Partitioned table",
  VIEW: "View",
  MATERIALIZED_VIEW: "Materialized view",
  FOREIGN_TABLE: "Foreign table",
  COLLECTION: "Collection",
};

export const KINDS = Object.keys(KIND_LABELS) as EntityKind[];

/**
 * "≈ 1.2M rows": estimates are never exact, and say so. Numbers follow the user's locale
 * (e.g. "12.5L" in India) unless one is given.
 */
export function formatRowEstimate(
  rows: number | undefined,
  kind: EntityKind,
  locale?: string,
): string | undefined {
  if (rows === undefined) return undefined;
  const compact = new Intl.NumberFormat(locale, { notation: "compact", maximumFractionDigits: 1 });
  return `≈ ${compact.format(rows)} ${kind === "COLLECTION" ? "documents" : "rows"}`;
}

export function formatBytes(bytes: number | undefined): string | undefined {
  if (bytes === undefined) return undefined;
  const units = ["B", "KB", "MB", "GB", "TB"];
  let value = bytes;
  let unit = 0;
  while (value >= 1024 && unit < units.length - 1) {
    value /= 1024;
    unit++;
  }
  return `${value.toFixed(value < 10 && unit > 0 ? 1 : 0)} ${units[unit] ?? "B"}`;
}

export function formatPercent(share: number): string {
  return `${String(Math.round(share * 100))}%`;
}
