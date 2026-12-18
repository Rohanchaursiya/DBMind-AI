import type { Schemas } from "@dbmind/api-client";
import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { beforeAll, beforeEach, describe, expect, it } from "vitest";
import { connectionFixture, fixtures, inWorkspace, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

const base = `*/api/v1/workspaces/${fixtures.workspace.id}/connections/${connectionFixture.id}`;
const ids = {
  customers: "0190c2b6-0000-7000-8000-00000000e001",
  orders: "0190c2b6-0000-7000-8000-00000000e002",
  events: "0190c2b6-0000-7000-8000-00000000e003",
};
const at = (entity?: string) =>
  inWorkspace(`/schema?db=${connectionFixture.id}${entity ? `&entity=${entity}` : ""}`);

const entities: Schemas["SchemaEntitySummary"][] = [
  { id: ids.events, schema: "app", name: "events", kind: "COLLECTION", fieldCount: 3 },
  {
    id: ids.customers,
    schema: "public",
    name: "customers",
    kind: "TABLE",
    fieldCount: 2,
    estimatedRows: 1200,
  },
  { id: ids.orders, schema: "public", name: "orders", kind: "TABLE", fieldCount: 2 },
];

const graph: Schemas["SchemaGraph"] = {
  truncated: false,
  nodes: [
    {
      id: ids.customers,
      schema: "public",
      name: "customers",
      kind: "TABLE",
      fieldCount: 2,
      keyFields: ["id"],
    },
    {
      id: ids.orders,
      schema: "public",
      name: "orders",
      kind: "TABLE",
      fieldCount: 2,
      keyFields: ["id", "customer_id"],
    },
    {
      id: ids.events,
      schema: "app",
      name: "events",
      kind: "COLLECTION",
      fieldCount: 3,
      keyFields: ["_id", "customerId"],
    },
  ],
  edges: [
    {
      id: "0190c2b6-0000-7000-8000-00000000f001",
      source: ids.orders,
      target: ids.customers,
      sourceFields: ["customer_id"],
      targetFields: ["id"],
      origin: "CONFIRMED",
    },
    {
      id: "0190c2b6-0000-7000-8000-00000000f002",
      source: ids.events,
      target: ids.customers,
      sourceFields: ["customerId"],
      targetFields: ["_id"],
      origin: "INFERRED",
      confidence: 0.9,
    },
  ],
};

const eventsDetail: Schemas["SchemaEntityDetail"] = {
  ...entities[0]!,
  fields: [
    {
      name: "_id",
      dataType: "objectId",
      nullable: false,
      primaryKey: true,
      observedTypes: ["objectId"],
      frequency: 1,
    },
    {
      name: "customerId",
      dataType: "objectId",
      nullable: false,
      primaryKey: false,
      observedTypes: ["objectId"],
      frequency: 1,
    },
    {
      name: "total",
      dataType: "int",
      nullable: true,
      primaryKey: false,
      observedTypes: ["int", "string"],
      frequency: 0.25,
    },
  ],
  indexes: [{ name: "_id_", fields: ["_id"], unique: true, primary: true }],
  references: [
    {
      id: "0190c2b6-0000-7000-8000-00000000f002",
      fromFields: ["customerId"],
      other: { id: ids.customers, schema: "public", name: "customers" },
      otherFields: ["_id"],
      origin: "INFERRED",
      confidence: 0.9,
    },
  ],
  referencedBy: [],
};

const customersDetail: Schemas["SchemaEntityDetail"] = {
  ...entities[1]!,
  fields: [{ name: "id", dataType: "bigint", nullable: false, primaryKey: true, observedTypes: [] }],
  indexes: [],
  references: [],
  referencedBy: [
    {
      id: "0190c2b6-0000-7000-8000-00000000f001",
      fromFields: ["id"],
      other: { id: ids.orders, schema: "public", name: "orders" },
      otherFields: ["customer_id"],
      origin: "CONFIRMED",
      name: "orders_customer_fk",
    },
  ],
};

function discovered() {
  server.use(
    http.get(`*/api/v1/workspaces/${fixtures.workspace.id}/connections`, () =>
      HttpResponse.json({ items: [connectionFixture] }),
    ),
    http.get(`${base}/schema`, () =>
      HttpResponse.json({
        connectionId: connectionFixture.id,
        snapshot: {
          id: "0190c2b6-0000-7000-8000-00000000a001",
          discoveredAt: new Date().toISOString(),
          entityCount: 3,
          relationshipCount: 2,
          truncated: false,
        },
      }),
    ),
    http.get(`${base}/schema/graph`, () => HttpResponse.json(graph)),
    http.get(`${base}/schema/entities`, ({ request }) => {
      const search = new URL(request.url).searchParams.get("search")?.toLowerCase() ?? "";
      return HttpResponse.json({ items: entities.filter((e) => e.name.includes(search)) });
    }),
    http.get(`${base}/schema/entities/:id`, ({ params }) =>
      HttpResponse.json(params.id === ids.events ? eventsDetail : customersDetail),
    ),
  );
}

// The page is lazily loaded (React Flow and ELK are large). Import it once up front, so that the
// first test does not spend its findBy timeout on the import: slower CI runners exceeded it.
beforeAll(async () => {
  await import("./pages/SchemaExplorerPage");
});

beforeEach(() => {
  server.use(...signedIn);
});

describe("schema explorer", () => {
  it("asks for a database when none is selected", async () => {
    renderAppAt(inWorkspace("/schema"));
    expect(await screen.findByText("Choose a database")).toBeInTheDocument();
  });

  it("explains when the database has not been discovered yet", async () => {
    server.use(http.get(`${base}/schema`, () => HttpResponse.json({ connectionId: connectionFixture.id })));
    renderAppAt(at());

    expect(await screen.findByText("Not discovered yet")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Open the connection" })).toHaveAttribute(
      "href",
      inWorkspace(`/connections/${connectionFixture.id}`),
    );
  });

  it("shows the diagram with confirmed and inferred relationships", async () => {
    discovered();
    renderAppAt(at());

    expect(await screen.findByText(/3 entities, 2 relationships/)).toBeInTheDocument();
    expect(await screen.findByTestId("entity-node-orders", {}, { timeout: 5000 })).toHaveTextContent(
      "customer_id",
    );
    expect(screen.getByTestId("entity-node-events")).toHaveTextContent("Collection");
    // Edges need measured nodes, which jsdom cannot do; the Playwright test checks them in a browser.
  });

  it("searches the entity list", async () => {
    discovered();
    const user = userEvent.setup();
    renderAppAt(at());

    const list = await screen.findByRole("list", { name: "Entities" });
    await waitFor(() => {
      expect(within(list).getAllByRole("button")).toHaveLength(3);
    });
    await user.type(screen.getByRole("searchbox", { name: "Search entities" }), "ord");

    await waitFor(() => {
      expect(within(list).getAllByRole("button")).toHaveLength(1);
    });
    expect(within(list).getByRole("button")).toHaveTextContent("orders");
  });

  it("shows an entity's details and follows its relationships", async () => {
    discovered();
    const user = userEvent.setup();
    const { router } = renderAppAt(at());

    const list = await screen.findByRole("list", { name: "Entities" });
    await user.click(await within(list).findByRole("button", { name: /events/ }));

    const details = await screen.findByRole("region", { name: "Details of events" });
    expect(router.state.location.search).toMatchObject({ entity: ids.events });
    expect(within(details).getByText("in 25% of documents")).toBeInTheDocument();
    expect(within(details).getByText("mixed types: int, string")).toBeInTheDocument();
    expect(within(details).getByText("inferred · 90%")).toBeInTheDocument();

    await user.click(within(details).getByRole("button", { name: "customers" }));
    const customers = await screen.findByRole("region", { name: "Details of customers" });
    expect(within(customers).getByText("foreign key")).toBeInTheDocument();
    expect(within(customers).getByText(/≈ .+ rows/)).toBeInTheDocument();

    await user.click(within(customers).getByRole("button", { name: "Close details" }));
    await waitFor(() => {
      expect(router.state.location.search).not.toHaveProperty("entity");
    });
  });
});

describe("schema changes", () => {
  const changes: Schemas["SchemaChangeInfo"][] = [
    {
      id: "0190c2b6-0000-7000-8000-00000000c001",
      detectedAt: new Date().toISOString(),
      snapshotId: "0190c2b6-0000-7000-8000-00000000b002",
      type: "FIELD_ADDED",
      schema: "public",
      entity: "customers",
      entityId: ids.customers,
      item: "phone",
      after: "text",
      breaking: false,
    },
    {
      id: "0190c2b6-0000-7000-8000-00000000c002",
      detectedAt: new Date().toISOString(),
      snapshotId: "0190c2b6-0000-7000-8000-00000000b002",
      type: "ENTITY_REMOVED",
      schema: "public",
      entity: "legacy_users",
      before: "TABLE",
      breaking: true,
    },
    {
      id: "0190c2b6-0000-7000-8000-00000000c003",
      detectedAt: "2026-12-01T09:00:00Z",
      snapshotId: "0190c2b6-0000-7000-8000-00000000b001",
      type: "FIELD_TYPE_CHANGED",
      schema: "public",
      entity: "orders",
      entityId: ids.orders,
      item: "total",
      before: "integer",
      after: "numeric",
      breaking: true,
    },
  ];

  it("lists changes by discovery, flags breaking ones, and opens entities in the diagram", async () => {
    discovered();
    server.use(http.get(`${base}/schema/changes`, () => HttpResponse.json({ items: changes })));
    const user = userEvent.setup();
    const { router } = renderAppAt(at());

    await user.click(await screen.findByRole("tab", { name: "Changes" }));
    expect(router.state.location.search).toMatchObject({ view: "changes" });

    const groups = await screen.findAllByRole("region", { name: /Changes found/ });
    expect(groups).toHaveLength(2);
    expect(within(groups[0]!).getByText("1 breaking change")).toBeInTheDocument();
    expect(within(groups[0]!).getByText(/Field phone added/)).toBeInTheDocument();
    expect(within(groups[0]!).getByText(/Dropped/)).toBeInTheDocument();
    expect(within(groups[1]!).getByText("integer → numeric")).toBeInTheDocument();

    await user.click(within(groups[0]!).getByRole("button", { name: "customers" }));

    expect(await screen.findByRole("region", { name: "Details of customers" })).toBeInTheDocument();
    expect(router.state.location.search).toMatchObject({ entity: ids.customers });
    expect(router.state.location.search).not.toHaveProperty("view");
  });

  it("keeps page state on this page: other pages and databases start fresh", async () => {
    discovered();
    server.use(http.get(`${base}/schema/changes`, () => HttpResponse.json({ items: [] })));
    renderAppAt(inWorkspace(`/schema?db=${connectionFixture.id}&view=changes&entity=${ids.orders}`));

    const overview = await screen.findByRole("link", { name: "Overview" });
    expect(new URL(overview.getAttribute("href") ?? "", "http://x").search).toBe(
      `?db=${connectionFixture.id}`,
    );
  });

  it("asks the API for the chosen time range", async () => {
    discovered();
    const fromParams: (string | null)[] = [];
    server.use(
      http.get(`${base}/schema/changes`, ({ request }) => {
        fromParams.push(new URL(request.url).searchParams.get("from"));
        return HttpResponse.json({ items: [] });
      }),
    );
    const user = userEvent.setup();
    renderAppAt(inWorkspace(`/schema?db=${connectionFixture.id}&view=changes`));

    expect(await screen.findByText("No changes")).toBeInTheDocument();
    await user.selectOptions(screen.getByRole("combobox", { name: "Time range" }), "all");

    await waitFor(() => {
      expect(fromParams.at(-1)).toBeNull();
    });
    expect(fromParams[0]).toMatch(/^\d{4}-\d{2}-\d{2}T/);
  });
});
