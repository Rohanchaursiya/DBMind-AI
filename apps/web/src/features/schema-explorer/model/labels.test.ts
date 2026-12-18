import { describe, expect, it } from "vitest";
import { formatRowEstimate } from "./labels";

describe("labels", () => {
  it("formats row estimates as estimates, in the given locale", () => {
    expect(formatRowEstimate(1_250_000, "TABLE", "en-US")).toBe("≈ 1.3M rows");
    expect(formatRowEstimate(1_250_000, "TABLE", "en-IN")).toBe("≈ 12.5L rows");
    expect(formatRowEstimate(3, "COLLECTION", "en-US")).toBe("≈ 3 documents");
    expect(formatRowEstimate(undefined, "TABLE")).toBeUndefined();
  });
});
