import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { Button } from "../primitives/Button";
import { ConfirmDialog } from "./ConfirmDialog";

function renderDialog(onConfirm = vi.fn().mockResolvedValue(undefined), confirmationText?: string) {
  render(
    <ConfirmDialog
      trigger={<Button>Delete</Button>}
      title="Delete workspace?"
      description="This cannot be undone."
      confirmLabel="Delete workspace"
      destructive
      onConfirm={onConfirm}
      {...(confirmationText ? { confirmationText } : {})}
    />,
  );
  return onConfirm;
}

describe("ConfirmDialog", () => {
  it("runs the action only after confirming", async () => {
    const user = userEvent.setup();
    const onConfirm = renderDialog();

    await user.click(screen.getByRole("button", { name: "Delete" }));
    expect(screen.getByRole("alertdialog", { name: "Delete workspace?" })).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Delete workspace" }));

    expect(onConfirm).toHaveBeenCalledOnce();
    expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument();
  });

  it("does nothing when cancelled", async () => {
    const user = userEvent.setup();
    const onConfirm = renderDialog();

    await user.click(screen.getByRole("button", { name: "Delete" }));
    await user.click(screen.getByRole("button", { name: "Cancel" }));

    expect(onConfirm).not.toHaveBeenCalled();
  });

  it("requires typing the confirmation text", async () => {
    const user = userEvent.setup();
    renderDialog(vi.fn().mockResolvedValue(undefined), "Payments");

    await user.click(screen.getByRole("button", { name: "Delete" }));
    const confirm = screen.getByRole("button", { name: "Delete workspace" });
    expect(confirm).toBeDisabled();

    await user.type(screen.getByLabelText(/to confirm/), "Payments");
    expect(confirm).toBeEnabled();
  });
});
