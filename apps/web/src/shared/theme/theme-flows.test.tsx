import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it } from "vitest";
import { inWorkspace, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";
import { setTheme } from "./index";

beforeEach(() => {
  localStorage.clear();
  setTheme("light");
});

describe("theme toggle", () => {
  it("sits before the account menu and switches every page", async () => {
    server.use(...signedIn);
    const user = userEvent.setup();
    renderAppAt(inWorkspace());

    const toggle = await screen.findByRole("button", { name: "Switch to dark theme" });
    const account = screen.getByRole("button", { name: /Account menu/ });
    expect(toggle.compareDocumentPosition(account) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(toggle.parentElement).toBe(account.parentElement); // side by side in the top bar

    await user.click(toggle);

    expect(document.documentElement).toHaveClass("dark");
    expect(screen.getByRole("button", { name: "Switch to light theme" })).toBeInTheDocument();
    expect(localStorage.getItem("dbmind.theme")).toBe("dark");
  });

  it("is on the sign-in pages too", async () => {
    const user = userEvent.setup();
    renderAppAt("/login");

    await user.click(await screen.findByRole("button", { name: "Switch to dark theme" }));

    expect(document.documentElement).toHaveClass("dark");
  });
});
