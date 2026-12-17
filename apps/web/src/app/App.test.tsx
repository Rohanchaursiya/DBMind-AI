import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it } from "vitest";
import { inWorkspace, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

describe("App shell (signed in)", () => {
  beforeEach(() => {
    server.use(...signedIn);
  });

  it("renders the sidebar, the current module and the user", async () => {
    renderAppAt(inWorkspace("/schema"));

    expect(await screen.findByRole("heading", { name: "Schema Explorer" })).toBeInTheDocument();
    expect(screen.getByRole("navigation", { name: "Main" })).toBeInTheDocument();
    expect(await screen.findByText("API 0.1.0-test")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Account menu for Ann Lee" })).toBeInTheDocument();
  });

  it("navigates between modules", async () => {
    renderAppAt(inWorkspace());
    await screen.findByRole("heading", { name: "Overview" });

    await userEvent.click(screen.getByRole("link", { name: "Documentation" }));

    expect(await screen.findByRole("heading", { name: "Documentation" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Documentation" })).toHaveAttribute("data-status", "active");
  });

  it("shows a not-found page for unknown paths", async () => {
    renderAppAt("/does-not-exist");
    expect(await screen.findByRole("heading", { name: "Page not found" })).toBeInTheDocument();
  });

  it("treats someone else's workspace as not found", async () => {
    renderAppAt("/w/0190c2b6-0000-7000-8000-0000000000ff/schema");
    expect(await screen.findByRole("heading", { name: "Page not found" })).toBeInTheDocument();
  });
});

describe("App shell (signed out)", () => {
  it("sends visitors to sign-in and remembers where they were going", async () => {
    const { router } = renderAppAt(inWorkspace("/schema?table=users"));

    expect(await screen.findByRole("heading", { name: "Sign in" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/login");
    expect(router.state.location.search).toEqual({ redirect: inWorkspace("/schema?table=users") });
  });
});
