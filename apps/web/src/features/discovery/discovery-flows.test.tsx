import type { Schemas } from "@dbmind/api-client";
import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it } from "vitest";
import { connectionFixture, fixtures, inWorkspace, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

const connectionUrl = `*/api/v1/workspaces/${fixtures.workspace.id}/connections/${connectionFixture.id}`;
const page = inWorkspace(`/connections/${connectionFixture.id}`);

const run = (overrides: Partial<Schemas["DiscoveryRun"]>): Schemas["DiscoveryRun"] => ({
  id: "0190c2b6-0000-7000-8000-0000000000d1",
  connectionId: connectionFixture.id,
  status: "QUEUED",
  trigger: "MANUAL",
  queuedAt: new Date().toISOString(),
  ...overrides,
});

beforeEach(() => {
  server.use(
    ...signedIn,
    http.get(connectionUrl, () => HttpResponse.json(connectionFixture)),
  );
});

describe("schema discovery", () => {
  it("starts a run and follows it until it completes", async () => {
    const states = [
      run({ status: "QUEUED" }),
      run({ status: "RUNNING" }),
      run({ status: "SUCCEEDED", entityCount: 5, changed: true }),
    ];
    let started = false;
    server.use(
      http.get(`${connectionUrl}/discoveries`, () =>
        HttpResponse.json({ items: started ? [states.length > 1 ? states.shift() : states[0]] : [] }),
      ),
      http.post(`${connectionUrl}/discoveries`, () => {
        started = true;
        return HttpResponse.json(run({}), { status: 202 });
      }),
    );
    const user = userEvent.setup();
    const { queryClient } = renderAppAt(page);
    // Something read from the old structure, e.g. by Schema Explorer
    const schemaKey = [
      "workspaces",
      fixtures.workspace.id,
      "connections",
      connectionFixture.id,
      "schema",
      "summary",
    ];
    queryClient.setQueryData(schemaKey, { connectionId: connectionFixture.id });

    expect(await screen.findByText("The structure has not been read yet.")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Rediscover" }));

    expect(await screen.findByText("Queued")).toBeInTheDocument();
    await waitFor(
      () => {
        expect(screen.getByText(/Found/)).toHaveTextContent("Found 5 tables, views and collections");
      },
      {
        timeout: 8000,
      },
    );
    expect(screen.getByText("Completed")).toBeInTheDocument();
    await waitFor(() => {
      expect(queryClient.getQueryState(schemaKey)?.isInvalidated).toBe(true);
    });
  }, 15_000);

  it("shows why a run failed", async () => {
    server.use(
      http.get(`${connectionUrl}/discoveries`, () =>
        HttpResponse.json({
          items: [run({ status: "FAILED", error: "[28P01] password authentication failed" })],
        }),
      ),
    );
    renderAppAt(page);

    expect(await screen.findByText("Discovery failed")).toBeInTheDocument();
    expect(screen.getByText(/password authentication failed/)).toBeInTheDocument();
  });

  it("lists earlier runs and disables rediscovery while one is active", async () => {
    server.use(
      http.get(`${connectionUrl}/discoveries`, () =>
        HttpResponse.json({
          items: [
            run({ status: "RUNNING" }),
            run({
              id: "0190c2b6-0000-7000-8000-0000000000d0",
              status: "SUCCEEDED",
              entityCount: 4,
              trigger: "CONNECTION_CREATED",
            }),
          ],
        }),
      ),
    );
    renderAppAt(page);

    expect(await screen.findByRole("list", { name: "Earlier runs" })).toHaveTextContent("4 entities");
    expect(screen.getByRole("button", { name: "Rediscover" })).toBeDisabled();
  });

  it("does not let viewers start runs", async () => {
    server.use(
      http.get(`*/api/v1/workspaces/${fixtures.workspace.id}`, () =>
        HttpResponse.json({ ...fixtures.workspace, role: "VIEWER" }),
      ),
    );
    renderAppAt(page);

    expect(await screen.findByText("Schema discovery")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Rediscover" })).not.toBeInTheDocument();
  });
});
