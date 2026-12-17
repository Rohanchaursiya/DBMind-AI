import type { Schemas } from "@dbmind/api-client";
import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it } from "vitest";
import { connectionFixture, fixtures, inWorkspace, problem, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

const base = `*/api/v1/workspaces/${fixtures.workspace.id}/connections`;

const connected = {
  ok: true,
  serverVersion: "17.2",
  capabilities: ["TEST_CONNECTION", "DISCOVER_SCHEMA", "QUERY_STATS"],
  warnings: ["This account can modify data. DBMind only reads, but a read-only account is recommended."],
  durationMs: 42,
  checkedAt: "2026-12-17T10:00:00Z",
};

async function fillPostgres() {
  const user = userEvent.setup();
  await user.type(await screen.findByLabelText("Name"), "Production DB");
  await user.type(screen.getByLabelText("Host"), "db.example.com");
  await user.type(screen.getByLabelText("Database"), "shop");
  await user.type(screen.getByLabelText("Username"), "reader");
  await user.type(screen.getByLabelText("Password"), "pw");
  return user;
}

beforeEach(() => {
  server.use(...signedIn);
});

describe("testing settings before saving", () => {
  it("shows what DBMind can do and what to fix", async () => {
    let sent: unknown;
    server.use(
      http.post(`${base}/test`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(connected);
      }),
    );
    renderAppAt(inWorkspace("/connections/new"));
    const user = await fillPostgres();

    await user.click(screen.getByRole("button", { name: "Test connection" }));

    expect(await screen.findByText("Connected to version 17.2")).toBeInTheDocument();
    const capabilities = screen.getByRole("list", { name: "What DBMind can do" });
    expect(within(capabilities).getByText("Read the schema")).toBeInTheDocument();
    expect(within(capabilities).getByText("Read query statistics")).toBeInTheDocument();
    expect(screen.getByText(/can modify data/)).toBeInTheDocument();
    expect(sent).toMatchObject({ settings: { type: "POSTGRESQL", host: "db.example.com", password: "pw" } });
  });

  it("explains a refused connection", async () => {
    server.use(
      http.post(`${base}/test`, () =>
        HttpResponse.json({
          ok: false,
          capabilities: [],
          warnings: [],
          error: 'FATAL: password authentication failed for user "reader"',
          durationMs: 30,
          checkedAt: "2026-12-17T10:00:00Z",
        }),
      ),
    );
    renderAppAt(inWorkspace("/connections/new"));
    const user = await fillPostgres();

    await user.click(screen.getByRole("button", { name: "Test connection" }));

    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("Could not connect");
    expect(alert).toHaveTextContent("password authentication failed");
  });

  it("reports a blocked host", async () => {
    server.use(
      http.post(`${base}/test`, () =>
        problem(
          422,
          "connection.host_not_allowed",
          "DBMind cannot connect to 169.254.169.254: it points to a private or reserved network.",
        ),
      ),
    );
    renderAppAt(inWorkspace("/connections/new"));
    const user = await fillPostgres();
    await user.clear(screen.getByLabelText("Host"));
    await user.type(screen.getByLabelText("Host"), "169.254.169.254");

    await user.click(screen.getByRole("button", { name: "Test connection" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("private or reserved network");
  });
});

describe("testing a saved connection", () => {
  it("runs the test and shows the stored result", async () => {
    let current: Schemas["Connection"] = { ...connectionFixture };
    server.use(
      http.get(`${base}/${connectionFixture.id}`, () => HttpResponse.json(current)),
      http.post(`${base}/${connectionFixture.id}/test`, () => {
        current = {
          ...current,
          status: "CONNECTED",
          serverVersion: "17.2",
          capabilities: ["DISCOVER_SCHEMA"],
          lastCheckedAt: new Date().toISOString(),
        };
        return HttpResponse.json(connected);
      }),
    );
    const user = userEvent.setup();
    renderAppAt(inWorkspace(`/connections/${connectionFixture.id}`));

    expect(await screen.findByText("Not tested yet.")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Test now" }));

    expect(await screen.findByText(/Connected to version 17.2/)).toBeInTheDocument();
    expect(screen.getByText(/Last tested/)).toBeInTheDocument();
  });

  it("passes the connection id so an empty password reuses the stored one", async () => {
    let sent: unknown;
    server.use(
      http.get(`${base}/${connectionFixture.id}`, () => HttpResponse.json(connectionFixture)),
      http.post(`${base}/test`, async ({ request }) => {
        sent = await request.json();
        return HttpResponse.json(connected);
      }),
    );
    const user = userEvent.setup();
    renderAppAt(inWorkspace(`/connections/${connectionFixture.id}`));

    await user.click(await screen.findByRole("button", { name: "Test connection" }));

    await screen.findByText("Connected to version 17.2");
    expect(sent).toMatchObject({ connectionId: connectionFixture.id, settings: { host: "db.internal" } });
    expect((sent as { settings: object }).settings).not.toHaveProperty("password");
  });
});
