import { describe, expect, it } from "vitest";
import type { Metric } from "../api/overview";
import { describeMetric } from "./metrics";

const metric = (overrides: Partial<Metric> & Pick<Metric, "key" | "unit">): Metric => ({
  status: "AVAILABLE",
  ...overrides,
});

describe("describeMetric", () => {
  it("formats each unit, and marks estimates", () => {
    expect(
      describeMetric(metric({ key: "DATABASE_SIZE", unit: "BYTES", value: 1536 }), "POSTGRESQL").value,
    ).toBe("1.5 KB");
    expect(
      describeMetric(metric({ key: "CACHE_HIT_RATIO", unit: "RATIO", value: 0.9871 }), "POSTGRESQL", "en-US")
        .value,
    ).toBe("98.7%");
    expect(
      describeMetric(metric({ key: "UPTIME", unit: "SECONDS", value: 3 * 86_400 }), "POSTGRESQL").value,
    ).toBe("3 days");
    expect(
      describeMetric(metric({ key: "ESTIMATED_ROWS", unit: "COUNT", value: 12_500 }), "POSTGRESQL", "en-US"),
    ).toMatchObject({ label: "Rows", value: "≈ 12.5K" });
    expect(describeMetric(metric({ key: "ESTIMATED_ROWS", unit: "COUNT", value: 3 }), "MONGODB").label).toBe(
      "Documents",
    );
  });

  it("gives the reason instead of a value, and tells unavailable from unsupported", () => {
    const unavailable = describeMetric(
      metric({ key: "CONNECTIONS", unit: "COUNT", status: "UNAVAILABLE", reason: "Grant clusterMonitor." }),
      "MONGODB",
    );
    expect(unavailable).toEqual({
      label: "Connections",
      missingLabel: "Not available",
      hint: "Grant clusterMonitor.",
    });

    const unsupported = describeMetric(
      metric({ key: "CACHE_HIT_RATIO", unit: "RATIO", status: "NOT_SUPPORTED", reason: "WiredTiger only." }),
      "MONGODB",
    );
    expect(unsupported.missingLabel).toBe("Not supported");
    expect(unsupported.value).toBeUndefined();
  });
});
