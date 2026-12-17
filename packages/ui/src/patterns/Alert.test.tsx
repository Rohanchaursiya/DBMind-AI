import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { Alert } from "./Alert";

describe("Alert", () => {
  it("announces danger alerts assertively", () => {
    render(<Alert tone="danger" title="Failed" />);
    expect(screen.getByRole("alert")).toHaveTextContent("Failed");
  });

  it("announces other tones politely", () => {
    render(<Alert tone="success" title="Saved" />);
    expect(screen.getByRole("status")).toHaveTextContent("Saved");
  });
});
