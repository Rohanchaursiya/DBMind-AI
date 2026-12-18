import { describe, expect, it } from "vitest";
import { formatBytes, formatPercent, formatRowEstimate } from "./labels";

describe("labels", () => {
  it("formats sizes, estimates and shares", () => {
    expect(formatBytes(512)).toBe("512 B");
    expect(formatBytes(1536)).toBe("1.5 KB");
    expect(formatBytes(5 * 1024 ** 3)).toBe("5.0 GB");
    expect(formatRowEstimate(1_250_000, "TABLE", "en-US")).toBe("≈ 1.3M rows");
    expect(formatRowEstimate(1_250_000, "TABLE", "en-IN")).toBe("≈ 12.5L rows");
    expect(formatRowEstimate(3, "COLLECTION", "en-US")).toBe("≈ 3 documents");
    expect(formatRowEstimate(undefined, "TABLE")).toBeUndefined();
    expect(formatPercent(0.254)).toBe("25%");
  });
});
