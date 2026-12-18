import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { StatCard } from "./StatCard";

describe("StatCard", () => {
  it("reads its label with its value", () => {
    render(<StatCard label="Database size" value="1.2 GB" hint="Including indexes" />);

    const card = screen.getByRole("region", { name: "Database size" });
    expect(card).toHaveTextContent("1.2 GB");
    expect(card).toHaveTextContent("Including indexes");
  });

  it("shows a missing value as missing, with the reason, never as zero", () => {
    render(<StatCard label="Connections" value={undefined} hint="Grant the monitoring role." />);

    const card = screen.getByRole("region", { name: "Connections" });
    expect(card).toHaveTextContent("Not available");
    expect(card).toHaveTextContent("Grant the monitoring role.");
    expect(card).not.toHaveTextContent("0");
  });
});
