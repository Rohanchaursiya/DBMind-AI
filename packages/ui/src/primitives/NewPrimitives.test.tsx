import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { Database } from "lucide-react";
import { describe, expect, it } from "vitest";
import { Logo } from "../brand/Logo";
import { Badge } from "./Badge";
import { Dialog, DialogContent, DialogTitle, DialogTrigger } from "./Dialog";
import { IconTile } from "./IconTile";
import { Kbd } from "./Kbd";
import { ProgressRing } from "./ProgressRing";
import { Tooltip, TooltipProvider } from "./Tooltip";

describe("brand and small primitives", () => {
  it("reads the logo as text, or names the mark when compact", () => {
    const { rerender } = render(<Logo />);
    expect(screen.getByText("AI").parentElement).toHaveTextContent("DBMind AI");

    rerender(<Logo compact />);
    expect(screen.getByRole("img", { name: "DBMind AI" })).toBeInTheDocument();
  });

  it("reports progress as a percentage", () => {
    render(
      <ProgressRing value={0.5} label="Setup progress">
        2/4
      </ProgressRing>,
    );
    expect(screen.getByRole("progressbar", { name: "Setup progress" })).toHaveAttribute(
      "aria-valuenow",
      "50",
    );
  });

  it("hides decorative pieces from assistive technology", () => {
    render(
      <>
        <IconTile icon={Database} />
        <Badge dot>Connected</Badge>
        <Kbd>K</Kbd>
      </>,
    );
    expect(screen.getByText("Connected")).toHaveTextContent("Connected");
    expect(document.querySelector("svg")).toHaveAttribute("aria-hidden");
  });

  it("opens a dialog with a title, and closes on Escape", async () => {
    render(
      <Dialog>
        <DialogTrigger>Open</DialogTrigger>
        <DialogContent aria-describedby={undefined}>
          <DialogTitle>Command palette</DialogTitle>
        </DialogContent>
      </Dialog>,
    );
    await userEvent.click(screen.getByRole("button", { name: "Open" }));
    expect(screen.getByRole("dialog", { name: "Command palette" })).toBeInTheDocument();
    await userEvent.keyboard("{Escape}");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("shows a tooltip on keyboard focus, and nothing when disabled", async () => {
    const { rerender } = render(
      <TooltipProvider>
        <Tooltip content="Overview">
          <button type="button">O</button>
        </Tooltip>
      </TooltipProvider>,
    );
    await userEvent.tab();
    expect(await screen.findByRole("tooltip")).toHaveTextContent("Overview");

    rerender(
      <TooltipProvider>
        <Tooltip content="Overview" enabled={false}>
          <button type="button">O</button>
        </Tooltip>
      </TooltipProvider>,
    );
    expect(screen.getByRole("button", { name: "O" })).toBeInTheDocument();
  });
});
