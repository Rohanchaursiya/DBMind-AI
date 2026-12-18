import { describe, expect, it } from "vitest";
import {
  formatBytes,
  formatCompact,
  formatDuration,
  formatPercent,
  formatRelativeTime,
  pluralize,
} from "./format";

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

describe("sizes, counts, shares and durations", () => {
  it("formats each at a glance", () => {
    expect(formatBytes(512)).toBe("512 B");
    expect(formatBytes(1536)).toBe("1.5 KB");
    expect(formatBytes(5 * 1024 ** 3)).toBe("5.0 GB");
    expect(formatCompact(12_500, "en-US")).toBe("12.5K");
    expect(formatPercent(0.254)).toBe("25%");
    expect(formatDuration(42)).toBe("42 seconds");
    expect(formatDuration(3 * 3600 + 59)).toBe("3 hours");
    expect(formatDuration(86_400)).toBe("1 day");
  });
});
