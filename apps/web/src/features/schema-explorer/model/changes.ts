import type { SchemaChange } from "../api/schema";

export type ChangeKind = "added" | "removed" | "changed";

export type ChangeDescription = {
  kind: ChangeKind;
  /** What happened, without the entity name: e.g. "Field phone added". */
  summary: string;
  /** Extra detail, e.g. "bigint → uuid". */
  detail?: string;
};

const arrow = (before?: string, after?: string) => `${before ?? "none"} → ${after ?? "none"}`;

/** One change in plain words. */
export function describeChange(change: SchemaChange): ChangeDescription {
  const item = change.item ?? "";
  switch (change.type) {
    case "ENTITY_ADDED":
      return {
        kind: "added",
        summary: "Created",
        ...(change.after ? { detail: change.after.toLowerCase().replace("_", " ") } : {}),
      };
    case "ENTITY_REMOVED":
      return { kind: "removed", summary: "Dropped" };
    case "ENTITY_KIND_CHANGED":
      return { kind: "changed", summary: "Kind changed", detail: arrow(change.before, change.after) };
    case "FIELD_ADDED":
      return {
        kind: "added",
        summary: `Field ${item} added`,
        ...(change.after ? { detail: change.after } : {}),
      };
    case "FIELD_REMOVED":
      return { kind: "removed", summary: `Field ${item} removed` };
    case "FIELD_TYPE_CHANGED":
      return {
        kind: "changed",
        summary: `Type of ${item} changed`,
        detail: arrow(change.before, change.after),
      };
    case "FIELD_NULLABILITY_CHANGED":
      return {
        kind: "changed",
        summary: change.after === "not null" ? `${item} is now required` : `${item} is now optional`,
      };
    case "FIELD_DEFAULT_CHANGED":
      return {
        kind: "changed",
        summary: `Default of ${item} changed`,
        detail: arrow(change.before, change.after),
      };
    case "FIELD_PRIMARY_KEY_CHANGED":
      return {
        kind: "changed",
        summary: change.after === "true" ? `${item} joined the primary key` : `${item} left the primary key`,
      };
    case "INDEX_ADDED":
      return {
        kind: "added",
        summary: `Index ${item} added`,
        ...(change.after ? { detail: change.after } : {}),
      };
    case "INDEX_REMOVED":
      return { kind: "removed", summary: `Index ${item} removed` };
    case "INDEX_CHANGED":
      return {
        kind: "changed",
        summary: `Index ${item} changed`,
        detail: arrow(change.before, change.after),
      };
    case "RELATIONSHIP_ADDED":
      return {
        kind: "added",
        summary: change.after === "INFERRED" ? "Inferred relationship found" : "Foreign key added",
        detail: item,
      };
    case "RELATIONSHIP_REMOVED":
      return { kind: "removed", summary: "Relationship removed", detail: item };
  }
}

export type ChangeGroup = { snapshotId: string; detectedAt: string; changes: SchemaChange[] };

/** Changes found by the same discovery, in order. The API returns them newest first and contiguous. */
export function groupBySnapshot(changes: readonly SchemaChange[]): ChangeGroup[] {
  const groups: ChangeGroup[] = [];
  for (const change of changes) {
    const last = groups.at(-1);
    if (last?.snapshotId === change.snapshotId) {
      last.changes.push(change);
    } else {
      groups.push({ snapshotId: change.snapshotId, detectedAt: change.detectedAt, changes: [change] });
    }
  }
  return groups;
}
