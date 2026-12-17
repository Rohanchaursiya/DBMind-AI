import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it } from "vitest";
import { fixtures, inWorkspace, problem, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

const analytics = { ...fixtures.workspace, id: "0190c2b6-0000-7000-8000-0000000000bb", name: "Analytics" };

beforeEach(() => {
  localStorage.clear();
  server.use(...signedIn);
});

describe("choosing a workspace", () => {
  it("opens the user's workspace from the root", async () => {
    const { router } = renderAppAt("/");

    await screen.findByRole("heading", { name: "Overview" });
    expect(router.state.location.pathname).toBe(inWorkspace());
  });

  it("reopens the last used workspace", async () => {
    server.use(
      http.get("*/api/v1/workspaces", () => HttpResponse.json({ items: [fixtures.workspace, analytics] })),
      http.get(`*/api/v1/workspaces/${analytics.id}`, () => HttpResponse.json(analytics)),
    );
    renderAppAt(`/w/${analytics.id}/docs`).unmount();
    await waitFor(() => {
      expect(localStorage.getItem("dbmind.lastWorkspaceId")).toBe(analytics.id);
    });

    const { router } = renderAppAt("/");

    await waitFor(() => {
      expect(router.state.location.pathname).toBe(`/w/${analytics.id}`);
    });
  });

  it("asks a new user to create their first workspace", async () => {
    let workspaces: (typeof fixtures.workspace)[] = [];
    server.use(
      http.get("*/api/v1/workspaces", () => HttpResponse.json({ items: workspaces })),
      http.post("*/api/v1/workspaces", async ({ request }) => {
        const { name } = (await request.json()) as { name: string };
        const created = { ...fixtures.workspace, name };
        workspaces = [created];
        return HttpResponse.json(created, { status: 201 });
      }),
    );
    const user = userEvent.setup();
    const { router } = renderAppAt("/");

    expect(await screen.findByRole("heading", { name: "Create your first workspace" })).toBeInTheDocument();
    await user.type(screen.getByLabelText("Workspace name"), "Payments");
    await user.click(screen.getByRole("button", { name: "Create workspace" }));

    await screen.findByRole("heading", { name: "Overview" });
    expect(router.state.location.pathname).toBe(inWorkspace());
  });

  it("shows a duplicate name next to the field", async () => {
    server.use(
      http.post("*/api/v1/workspaces", () =>
        problem(409, "workspace.name_taken", "You already have a workspace with this name."),
      ),
    );
    const user = userEvent.setup();
    renderAppAt("/workspaces/new");

    await user.type(await screen.findByLabelText("Workspace name"), "Payments");
    await user.click(screen.getByRole("button", { name: "Create workspace" }));

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "You already have a workspace with this name.",
    );
  });

  it("switches workspaces from the top bar", async () => {
    server.use(
      http.get("*/api/v1/workspaces", () => HttpResponse.json({ items: [fixtures.workspace, analytics] })),
      http.get(`*/api/v1/workspaces/${analytics.id}`, () => HttpResponse.json(analytics)),
    );
    const user = userEvent.setup();
    const { router } = renderAppAt(inWorkspace("/schema"));

    await user.click(await screen.findByRole("button", { name: "Switch workspace" }));
    await user.click(await screen.findByRole("menuitem", { name: "Analytics" }));

    await waitFor(() => {
      expect(router.state.location.pathname).toBe(`/w/${analytics.id}`);
    });
    expect(await screen.findByRole("button", { name: "Switch workspace" })).toHaveTextContent("Analytics");
  });
});

describe("workspace settings", () => {
  it("renames the workspace", async () => {
    server.use(
      http.patch("*/api/v1/workspaces/:id", async ({ request }) => {
        const { name } = (await request.json()) as { name: string };
        return HttpResponse.json({ ...fixtures.workspace, name });
      }),
    );
    const user = userEvent.setup();
    renderAppAt(inWorkspace("/settings"));

    const field = await screen.findByLabelText("Workspace name");
    await user.clear(field);
    await user.type(field, "Payments EU");
    await user.click(screen.getByRole("button", { name: "Save" }));

    await waitFor(() => {
      expect(screen.getByRole("button", { name: "Switch workspace" })).toHaveTextContent("Payments EU");
    });
  });

  it("deletes the workspace after typing its name", async () => {
    let deleted = false;
    server.use(
      http.delete("*/api/v1/workspaces/:id", () => {
        deleted = true;
        return new HttpResponse(null, { status: 204 });
      }),
      http.get("*/api/v1/workspaces", () =>
        HttpResponse.json({ items: deleted ? [] : [fixtures.workspace] }),
      ),
    );
    const user = userEvent.setup();
    const { router } = renderAppAt(inWorkspace("/settings"));

    await user.click(await screen.findByRole("button", { name: "Delete workspace" }));
    const dialog = await screen.findByRole("alertdialog");
    await user.type(within(dialog).getByLabelText(/to confirm/), "Payments");
    await user.click(within(dialog).getByRole("button", { name: "Delete workspace" }));

    expect(await screen.findByRole("heading", { name: "Create your first workspace" })).toBeInTheDocument();
    expect(deleted).toBe(true);
    expect(router.state.location.pathname).toBe("/workspaces/new");
  });

  it("hides admin actions from viewers", async () => {
    server.use(
      http.get("*/api/v1/workspaces/:id", () => HttpResponse.json({ ...fixtures.workspace, role: "VIEWER" })),
    );
    renderAppAt(inWorkspace("/settings"));

    expect(await screen.findByText("Only owners and admins can rename this workspace.")).toBeInTheDocument();
    expect(screen.queryByLabelText("Workspace name")).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Delete workspace" })).not.toBeInTheDocument();
  });
});
