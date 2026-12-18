import { describe, expect, it } from "vitest";
import { formatRelativeTime, pluralize } from "./format";

describe("formatRelativeTime", () => {
  const now = new Date("2026-12-17T12:00:00Z");

  it("uses the largest fitting unit", () => {
    expect(formatRelativeTime("2026-12-17T11:57:00Z", now)).toMatch(/3 minutes ago/);
    expect(formatRelativeTime("2026-12-16T12:00:00Z", now)).toMatch(/yesterday|1 day ago/);
  });
});

describe("pluralize", () => {
  it("uses the singular for one", () => {
    expect(pluralize(1, "entity", "entities")).toBe("1 entity");
    expect(pluralize(3, "entity", "entities")).toBe("3 entities");
    expect(pluralize(0, "relationship")).toBe("0 relationships");
  });
});
