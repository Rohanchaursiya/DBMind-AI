import { beforeEach, describe, expect, it } from "vitest";
import type { Workspace } from "../api/workspaces";
import { preferredWorkspace, rememberWorkspace } from "./last-workspace";

const workspace = (id: string): Workspace => ({
  id,
  name: id,
  role: "OWNER",
  createdAt: "2026-12-17T10:00:00Z",
});

describe("preferredWorkspace", () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it("returns the last used workspace", () => {
    rememberWorkspace("b");
    expect(preferredWorkspace([workspace("a"), workspace("b")])?.id).toBe("b");
  });

  it("falls back to the first when the last one is gone", () => {
    rememberWorkspace("deleted");
    expect(preferredWorkspace([workspace("a"), workspace("b")])?.id).toBe("a");
  });

  it("returns nothing when there are no workspaces", () => {
    expect(preferredWorkspace([])).toBeUndefined();
  });
});
