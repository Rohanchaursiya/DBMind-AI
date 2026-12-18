import type { Schemas } from "@dbmind/api-client";
import { screen, within } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it } from "vitest";
import { connectionFixture, fixtures, inWorkspace, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

const base = `*/api/v1/workspaces/${fixtures.workspace.id}/connections/${connectionFixture.id}`;
const page = inWorkspace(`?db=${connectionFixture.id}`);

const connected = {
  ...connectionFixture,
  status: "CONNECTED",
  serverVersion: "17.2",
  lastCheckedAt: new Date().toISOString(),
} satisfies Schemas["Connection"];

const metrics: Schemas["Metric"][] = [
  { key: "DATABASE_SIZE", unit: "BYTES", status: "AVAILABLE", value: 52_428_800 },
  { key: "INDEX_SIZE", unit: "BYTES", status: "AVAILABLE", value: 1_048_576 },
  { key: "INDEX_COUNT", unit: "COUNT", status: "AVAILABLE", value: 12 },
  { key: "ESTIMATED_ROWS", unit: "COUNT", status: "UNAVAILABLE", reason: "No table has been analyzed yet." },
  { key: "CONNECTIONS", unit: "COUNT", status: "AVAILABLE", value: 4 },
  { key: "CACHE_HIT_RATIO", unit: "RATIO", status: "NOT_SUPPORTED", reason: "Not measured on this engine." },
  { key: "UPTIME", unit: "SECONDS", status: "AVAILABLE", value: 3 * 86_400 },
];

function database({
  overview = { connectionId: connectionFixture.id, collectedAt: new Date().toISOString(), metrics },
  summary = {
    connectionId: connectionFixture.id,
    snapshot: {
      id: "0190c2b6-0000-7000-8000-00000000b001",
      discoveredAt: new Date().toISOString(),
      entityCount: 5,
      relationshipCount: 3,
      truncated: false,
    },
    recentChanges: { since: new Date().toISOString(), total: 3, breaking: 1 },
  },
  runs = [] as Schemas["DiscoveryRun"][],
}: {
  overview?: Schemas["DatabaseOverview"];
  summary?: Schemas["SchemaSummary"];
  runs?: Schemas["DiscoveryRun"][];
} = {}) {
  server.use(
    http.get(base, () => HttpResponse.json(connected)),
    http.get(`${base}/overview`, () => HttpResponse.json(overview)),
    http.get(`${base}/schema`, () => HttpResponse.json(summary)),
    http.get(`${base}/discoveries`, () => HttpResponse.json({ items: runs })),
  );
}

beforeEach(() => {
  server.use(
    ...signedIn,
    http.get(`*/api/v1/workspaces/${fixtures.workspace.id}/connections`, () =>
      HttpResponse.json({ items: [connected] }),
    ),
  );
});

describe("overview", () => {
  it("asks to choose a database first", async () => {
    renderAppAt(inWorkspace());

    expect(await screen.findByRole("heading", { name: "Overview" })).toBeInTheDocument();
    expect(screen.getByText("Choose a database")).toBeInTheDocument();
  });

  it("shows the database's figures, and why a missing one is missing", async () => {
    database();
    renderAppAt(page);

    expect(await screen.findByText("Production DB · PostgreSQL 17.2")).toBeInTheDocument();
    expect(await screen.findByRole("region", { name: "Database size" })).toHaveTextContent("50 MB");
    expect(screen.getByRole("region", { name: "Indexes" })).toHaveTextContent("12");
    expect(screen.getByRole("region", { name: "Server uptime" })).toHaveTextContent("3 days");

    const rows = screen.getByRole("region", { name: "Rows" });
    expect(rows).toHaveTextContent("Not available");
    expect(rows).toHaveTextContent("No table has been analyzed yet.");
    expect(within(rows).queryByText("0")).not.toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Cache hit ratio" })).toHaveTextContent("Not supported");
    expect(screen.getByText(/Measured/)).toBeInTheDocument();
  });

  it("summarises structure, recent changes and connection health, with links to the details", async () => {
    database({
      runs: [
        {
          id: "0190c2b6-0000-7000-8000-0000000000d1",
          connectionId: connectionFixture.id,
          status: "SUCCEEDED",
          trigger: "MANUAL",
          queuedAt: new Date().toISOString(),
          finishedAt: new Date().toISOString(),
          entityCount: 5,
          changed: true,
        },
      ],
    });
    renderAppAt(page);

    const structure = await screen.findByRole("region", { name: "Structure" });
    expect(await within(structure).findByText("5")).toBeInTheDocument();
    expect(within(structure).getByText("3")).toBeInTheDocument();
    expect(within(structure).getByRole("link", { name: "Explore the schema" })).toHaveAttribute(
      "href",
      inWorkspace(`/schema?db=${connectionFixture.id}`),
    );

    const changes = screen.getByRole("region", { name: "Schema changes" });
    expect(within(changes).getByText("Breaking").nextSibling).toHaveTextContent("1");
    expect(within(changes).getByRole("link", { name: "See all changes" }).getAttribute("href")).toContain(
      "view=changes",
    );

    const health = screen.getByRole("region", { name: "Connection" });
    expect(await within(health).findByText("Connected")).toBeInTheDocument();
    expect(within(health).getByText("Completed")).toBeInTheDocument();
    expect(within(health).getByText("Found 5 entities")).toBeInTheDocument();
  });

  it("before the first discovery, says what is coming instead of showing zeros", async () => {
    database({
      overview: {
        connectionId: connectionFixture.id,
        metrics: metrics.map((metric) => ({
          key: metric.key,
          unit: metric.unit,
          status: "UNAVAILABLE",
          reason: "Statistics are read with each successful discovery; none has finished yet.",
        })),
      },
      summary: {
        connectionId: connectionFixture.id,
        recentChanges: { since: new Date().toISOString(), total: 0, breaking: 0 },
      },
      runs: [
        {
          id: "0190c2b6-0000-7000-8000-0000000000d1",
          connectionId: connectionFixture.id,
          status: "RUNNING",
          trigger: "CONNECTION_CREATED",
          queuedAt: new Date().toISOString(),
        },
      ],
    });
    renderAppAt(page);

    expect(await screen.findByText("Discovery in progress")).toBeInTheDocument();
    expect(await screen.findByRole("region", { name: "Database size" })).toHaveTextContent("Not available");
    expect(screen.getByText("Not discovered yet")).toBeInTheDocument();
    expect(screen.queryByText(/Measured/)).not.toBeInTheDocument();
  });
});
