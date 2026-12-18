import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { ThemeToggle } from "./ThemeToggle";

describe("ThemeToggle", () => {
  it("says where a click takes you, and calls back", async () => {
    const onToggle = vi.fn();
    const { rerender } = render(<ThemeToggle theme="light" onToggle={onToggle} />);

    await userEvent.click(screen.getByRole("button", { name: "Switch to dark theme" }));
    expect(onToggle).toHaveBeenCalledOnce();

    rerender(<ThemeToggle theme="dark" onToggle={onToggle} />);
    expect(screen.getByRole("button", { name: "Switch to light theme" })).toBeInTheDocument();
  });
});
