import { describe, expect, it } from "vitest";
import { safeRedirect } from "./safe-redirect";

describe("safeRedirect", () => {
  it("keeps same-site paths", () => {
    expect(safeRedirect("/schema?table=users")).toBe("/schema?table=users");
  });

  it.each(["https://evil.com", "//evil.com", "/\\evil.com", "javascript:alert(1)", "", undefined, 42])(
    "rejects %s",
    (target) => {
      expect(safeRedirect(target)).toBe("/");
    },
  );
});
