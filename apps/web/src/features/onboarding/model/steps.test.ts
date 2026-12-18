import { describe, expect, it } from "vitest";
import { setupSteps } from "./steps";

describe("setupSteps", () => {
  it("marks each step from what the workspace has", () => {
    const steps = setupSteps({ hasConnection: true, connected: true, discovered: false, explored: false });

    expect(steps.map((step) => [step.id, step.done])).toEqual([
      ["connect", true],
      ["test", true],
      ["discover", false],
      ["explore", false],
    ]);
  });
});
