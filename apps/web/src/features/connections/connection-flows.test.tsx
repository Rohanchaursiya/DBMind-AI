import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it } from "vitest";
import { connectionFixture, fixtures, inWorkspace, problem, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

const connectionsUrl = `*/api/v1/workspaces/${fixtures.workspace.id}/connections`;

/** An in-memory connections API, so flows can add, edit and list. */
function fakeConnectionsApi(initial: (typeof connectionFixture)[] = []) {
  let connections = [...initial];
  const requests: { method: string; body: unknown }[] = [];
  server.use(
    http.get(connectionsUrl, () => HttpResponse.json({ items: connections })),
    http.get(`${connectionsUrl}/:id`, ({ params }) => {
      const found = connections.find((c) => c.id === params.id);
      return found ? HttpResponse.json(found) : problem(404, "connection.not_found");
    }),
    http.post(connectionsUrl, async ({ request }) => {
      const body = (await request.json()) as { name: string };
      requests.push({ method: "POST", body });
      const created = { ...connectionFixture, id: "0190c2b6-0000-7000-8000-0000000000c9", name: body.name };
      connections = [...connections, created];
      return HttpResponse.json(created, { status: 201 });
    }),
    http.put(`${connectionsUrl}/:id`, async ({ request, params }) => {
      const body = (await request.json()) as { name: string };
      requests.push({ method: "PUT", body });
      connections = connections.map((c) => (c.id === params.id ? { ...c, name: body.name } : c));
      return HttpResponse.json(connections.find((c) => c.id === params.id));
    }),
    http.delete(`${connectionsUrl}/:id`, ({ params }) => {
      connections = connections.filter((c) => c.id !== params.id);
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return requests;
}

beforeEach(() => {
  server.use(...signedIn);
});

describe("connections", () => {
  it("adds a PostgreSQL connection from the empty state", async () => {
    const requests = fakeConnectionsApi();
    const user = userEvent.setup();
    const { router } = renderAppAt(inWorkspace("/connections"));

    await user.click(await screen.findByRole("link", { name: "Add connection" }));
    await user.type(await screen.findByLabelText("Name"), "Production DB");
    await user.type(screen.getByLabelText("Host"), "db.internal");
    await user.type(screen.getByLabelText("Database"), "shop");
    await user.type(screen.getByLabelText("Username"), "reader");
    await user.type(screen.getByLabelText("Password"), "s3cret");
    await user.click(screen.getByRole("button", { name: "Add connection" }));

    expect(await screen.findByRole("link", { name: "Production DB" })).toBeInTheDocument();
    expect(router.state.location.search).toEqual({ db: "0190c2b6-0000-7000-8000-0000000000c9" });
    expect(requests[0]?.body).toMatchObject({
      name: "Production DB",
      environment: "PRODUCTION",
      settings: { type: "POSTGRESQL", host: "db.internal", port: 5432, password: "s3cret", tls: true },
    });
  });

  it("switches the form to MongoDB and checks the connection string", async () => {
    const requests = fakeConnectionsApi();
    const user = userEvent.setup();
    renderAppAt(inWorkspace("/connections/new"));

    await user.click(await screen.findByRole("radio", { name: "MongoDB" }));
    await user.type(screen.getByLabelText("Name"), "Events");
    await user.type(screen.getByLabelText("Connection string"), "https://not-mongo");
    await user.type(screen.getByLabelText("Database"), "events");
    await user.click(screen.getByRole("button", { name: "Add connection" }));
    expect(
      await screen.findByText("Use a mongodb:// or mongodb+srv:// connection string."),
    ).toBeInTheDocument();

    await user.clear(screen.getByLabelText("Connection string"));
    await user.type(screen.getByLabelText("Connection string"), "mongodb+srv://u:p@cluster0.example.net");
    await user.click(screen.getByRole("button", { name: "Add connection" }));

    await waitFor(() => {
      expect(requests[0]?.body).toMatchObject({ settings: { type: "MONGODB", databaseName: "events" } });
    });
  });

  it("edits without resending the password when it is left empty", async () => {
    const requests = fakeConnectionsApi([connectionFixture]);
    const user = userEvent.setup();
    renderAppAt(inWorkspace(`/connections/${connectionFixture.id}`));

    const name = await screen.findByLabelText("Name");
    expect(screen.getByLabelText("Host")).toHaveValue("db.internal");
    expect(screen.getByLabelText("Port")).toHaveValue("5432");
    expect(screen.getByLabelText("Password")).toHaveValue("");
    await user.clear(name);
    await user.type(name, "Primary");
    await user.click(screen.getByRole("button", { name: "Save changes" }));

    await waitFor(() => {
      expect(requests[0]?.method).toBe("PUT");
    });
    expect(requests[0]?.body).toMatchObject({ name: "Primary" });
    expect((requests[0]?.body as { settings: object }).settings).not.toHaveProperty("password");
  });

  it("deletes a connection after confirming", async () => {
    fakeConnectionsApi([connectionFixture]);
    const user = userEvent.setup();
    const { router } = renderAppAt(
      inWorkspace(`/connections/${connectionFixture.id}?db=${connectionFixture.id}`),
    );

    await user.click(await screen.findByRole("button", { name: "Delete connection" }));
    await user.click(
      within(await screen.findByRole("alertdialog")).getByRole("button", { name: "Delete connection" }),
    );

    expect(await screen.findByText("No databases connected yet")).toBeInTheDocument();
    expect(router.state.location.pathname).toBe(inWorkspace("/connections"));
    expect(router.state.location.search).not.toHaveProperty("db"); // a deleted database is no longer selected
  });

  it("opening a connection selects its database for the other modules", async () => {
    fakeConnectionsApi([connectionFixture]);
    const user = userEvent.setup();
    const { router } = renderAppAt(inWorkspace("/connections"));

    await user.click(await screen.findByRole("link", { name: connectionFixture.name }));

    await waitFor(() => {
      expect(router.state.location.search).toMatchObject({ db: connectionFixture.id });
    });
    expect(screen.getByRole("link", { name: "Overview" })).toHaveAttribute(
      "href",
      inWorkspace(`?db=${connectionFixture.id}`),
    );
  });

  it("shows a duplicate name from the server above the form", async () => {
    fakeConnectionsApi();
    server.use(
      http.post(connectionsUrl, () =>
        problem(409, "connection.name_taken", "This workspace already has a connection with this name."),
      ),
    );
    const user = userEvent.setup();
    renderAppAt(inWorkspace("/connections/new"));

    await user.type(await screen.findByLabelText("Name"), "Production DB");
    await user.type(screen.getByLabelText("Host"), "db");
    await user.type(screen.getByLabelText("Database"), "shop");
    await user.type(screen.getByLabelText("Username"), "reader");
    await user.type(screen.getByLabelText("Password"), "pw");
    await user.click(screen.getByRole("button", { name: "Add connection" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("already has a connection with this name");
  });

  it("does not offer changes to viewers", async () => {
    fakeConnectionsApi([connectionFixture]);
    server.use(
      http.get(`*/api/v1/workspaces/${fixtures.workspace.id}`, () =>
        HttpResponse.json({ ...fixtures.workspace, role: "VIEWER" }),
      ),
    );
    renderAppAt(inWorkspace("/connections"));

    expect(await screen.findByRole("link", { name: "Production DB" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Add connection" })).not.toBeInTheDocument();
  });
});

describe("database selector", () => {
  it("selects a database and keeps it while moving between modules", async () => {
    fakeConnectionsApi([connectionFixture]);
    const user = userEvent.setup();
    const { router } = renderAppAt(inWorkspace());

    await user.click(await screen.findByRole("button", { name: "Select database" }));
    await user.click(await screen.findByRole("menuitem", { name: /Production DB/ }));
    await waitFor(() => {
      expect(router.state.location.search).toEqual({ db: connectionFixture.id });
    });

    await user.click(screen.getByRole("link", { name: "Schema Explorer" }));

    await screen.findByRole("heading", { name: "Schema Explorer" });
    expect(router.state.location.search).toEqual({ db: connectionFixture.id });
    expect(screen.getByRole("button", { name: "Select database" })).toHaveTextContent("Production DB");
  });

  it("invites admins to connect a first database", async () => {
    renderAppAt(inWorkspace());
    expect(await screen.findByRole("button", { name: "Connect a database" })).toBeInTheDocument();
  });
});
