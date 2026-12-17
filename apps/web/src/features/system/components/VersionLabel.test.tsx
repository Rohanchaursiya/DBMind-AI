import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { VersionLabel } from "./VersionLabel";

describe("VersionLabel", () => {
  it("shows the version", () => {
    render(<VersionLabel status="success" version="1.2.3" />);
    expect(screen.getByText("API 1.2.3")).toBeInTheDocument();
  });

  it("says when the API is unavailable", () => {
    render(<VersionLabel status="error" />);
    expect(screen.getByText("API unavailable")).toBeInTheDocument();
  });
});
