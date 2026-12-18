import type { Schemas } from "@dbmind/api-client";
import { describe, expect, it } from "vitest";
import { describeChange, groupBySnapshot } from "./changes";

const change = (overrides: Partial<Schemas["SchemaChangeInfo"]>): Schemas["SchemaChangeInfo"] => ({
  id: "c1",
  detectedAt: "2026-12-17T10:00:00Z",
  snapshotId: "s1",
  type: "FIELD_ADDED",
  schema: "public",
  entity: "customers",
  breaking: false,
  ...overrides,
});

describe("describeChange", () => {
  it("puts each kind of change in plain words", () => {
    expect(describeChange(change({ type: "FIELD_ADDED", item: "phone", after: "text" }))).toEqual({
      kind: "added",
      summary: "Field phone added",
      detail: "text",
    });
    expect(
      describeChange(change({ type: "FIELD_TYPE_CHANGED", item: "id", before: "integer", after: "bigint" })),
    ).toEqual({
      kind: "changed",
      summary: "Type of id changed",
      detail: "integer → bigint",
    });
    expect(
      describeChange(change({ type: "FIELD_NULLABILITY_CHANGED", item: "email", after: "not null" })).summary,
    ).toBe("email is now required");
    expect(describeChange(change({ type: "ENTITY_REMOVED" }))).toEqual({
      kind: "removed",
      summary: "Dropped",
    });
    expect(
      describeChange(
        change({ type: "RELATIONSHIP_ADDED", item: "userId → shop.users(_id)", after: "INFERRED" }),
      ).summary,
    ).toBe("Inferred relationship found");
  });
});

describe("groupBySnapshot", () => {
  it("groups consecutive changes of the same discovery", () => {
    const groups = groupBySnapshot([
      change({ id: "a", snapshotId: "s2" }),
      change({ id: "b", snapshotId: "s2" }),
      change({ id: "c", snapshotId: "s1" }),
    ]);

    expect(groups.map((group) => [group.snapshotId, group.changes.length])).toEqual([
      ["s2", 2],
      ["s1", 1],
    ]);
  });
});
