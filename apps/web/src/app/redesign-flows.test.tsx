import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it } from "vitest";
import { rank } from "@/features/command-palette/components/CommandPalette";
import { setCommandPaletteOpen } from "@/features/command-palette";
import { resetSidebarPreference } from "@/shared/preferences/sidebar";
import { connectionFixture, fixtures, inWorkspace, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

const connectionsUrl = `*/api/v1/workspaces/${fixtures.workspace.id}/connections`;
const base = `${connectionsUrl}/${connectionFixture.id}`;

beforeEach(() => {
  localStorage.clear();
  resetSidebarPreference();
  setCommandPaletteOpen(false);
  server.use(...signedIn);
});

describe("sidebar", () => {
  it("groups what works today first and marks upcoming modules", async () => {
    renderAppAt(inWorkspace());

    const nav = await screen.findByRole("navigation", { name: "Main" });
    expect(within(nav).getByText("Insights")).toBeInTheDocument();
    expect(within(nav).getByRole("link", { name: /Alerts.*Soon/ })).toBeInTheDocument();
    expect(within(nav).getByRole("link", { name: "Schema Explorer" })).toBeInTheDocument();
  });

  it("collapses to an icon rail, keeps names for assistive tech, and remembers it", async () => {
    const user = userEvent.setup();
    renderAppAt(inWorkspace());

    await user.click(await screen.findByRole("button", { name: "Collapse sidebar" }));

    expect(screen.getByRole("link", { name: "Schema Explorer" })).not.toHaveTextContent("Schema Explorer");
    expect(localStorage.getItem("dbmind.sidebar")).toBe("collapsed");

    await user.keyboard("{Control>}b{/Control}");
    expect(screen.getByRole("button", { name: "Collapse sidebar" })).toBeInTheDocument();
    expect(localStorage.getItem("dbmind.sidebar")).toBe("expanded");
  });
});

describe("upcoming modules", () => {
  it("preview what is coming instead of a dead end", async () => {
    renderAppAt(inWorkspace("/usage"));

    expect(await screen.findByRole("heading", { name: "Usage Intelligence" })).toBeInTheDocument();
    expect(screen.getByText("Coming in Phase 2")).toBeInTheDocument();
    expect(screen.getByText("Top queries by calls and time")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Explore your schema/ })).toHaveAttribute(
      "href",
      inWorkspace("/schema"),
    );
  });
});

describe("command palette", () => {
  it("opens with the keyboard and jumps to a page", async () => {
    const user = userEvent.setup();
    const { router } = renderAppAt(inWorkspace());
    await screen.findByRole("navigation", { name: "Main" });

    await user.keyboard("{Control>}k{/Control}");
    const palette = await screen.findByRole("dialog", { name: "Command palette" });
    await user.type(within(palette).getByRole("combobox"), "schema");
    await user.keyboard("{Enter}");

    await waitFor(() => {
      expect(router.state.location.pathname).toBe(inWorkspace("/schema"));
    });
    expect(screen.queryByRole("dialog", { name: "Command palette" })).not.toBeInTheDocument();
  });

  it("finds tables of the selected database, without loose matches", async () => {
    server.use(
      http.get(connectionsUrl, () => HttpResponse.json({ items: [connectionFixture] })),
      http.get(`${base}/schema/entities`, ({ request }) =>
        HttpResponse.json({
          items:
            new URL(request.url).searchParams.get("search") === "ord"
              ? [
                  {
                    id: "0190c2b6-0000-7000-8000-0000000000e1",
                    schema: "public",
                    name: "orders",
                    kind: "TABLE",
                    fieldCount: 3,
                  },
                ]
              : [],
        }),
      ),
    );
    const user = userEvent.setup();
    const { router } = renderAppAt(inWorkspace(`?db=${connectionFixture.id}`));
    await screen.findByRole("navigation", { name: "Main" });

    await user.click(screen.getByRole("button", { name: /Search or jump to/ }));
    await user.type(within(await screen.findByRole("dialog")).getByRole("combobox"), "ord");

    const option = await screen.findByRole("option", { name: /orders/ });
    expect(screen.queryByRole("option", { name: /Database Connections/ })).not.toBeInTheDocument();
    await user.click(option);

    await waitFor(() => {
      expect(router.state.location.search).toMatchObject({ entity: "0190c2b6-0000-7000-8000-0000000000e1" });
    });
  });

  it("runs actions, such as switching the theme", async () => {
    const user = userEvent.setup();
    renderAppAt(inWorkspace());
    await screen.findByRole("navigation", { name: "Main" });
    const wasDark = document.documentElement.classList.contains("dark");

    await user.keyboard("{Control>}k{/Control}");
    await user.type(within(await screen.findByRole("dialog")).getByRole("combobox"), "theme");
    await user.keyboard("{Enter}");

    expect(document.documentElement.classList.contains("dark")).toBe(!wasDark);
  });

  it("ranks word starts above inner matches and ignores scattered letters", () => {
    expect(rank("", "ord", ["orders"])).toBe(1);
    expect(rank("", "ord", ["order_items"])).toBe(1);
    expect(rank("", "exp", ["Schema Explorer"])).toBe(0.9);
    expect(rank("", "ord", ["Database Connections"])).toBe(0);
    expect(rank("", "dark", ["Switch to dark theme", "theme"])).toBe(0.9);
  });
});

describe("setup guide", () => {
  it("guides a new workspace step by step and can be hidden", async () => {
    const user = userEvent.setup();
    renderAppAt(inWorkspace());

    const guide = await screen.findByRole("region", { name: "Get started" });
    expect(within(guide).getByRole("progressbar", { name: "Setup progress" })).toHaveAttribute(
      "aria-valuenow",
      "0",
    );
    expect(within(guide).getByRole("link", { name: "Add a connection" })).toHaveAttribute(
      "href",
      inWorkspace("/connections/new"),
    );

    await user.click(within(guide).getByRole("button", { name: "Hide the setup guide" }));
    expect(screen.queryByRole("region", { name: "Get started" })).not.toBeInTheDocument();
  });

  it("tracks progress from the workspace's data", async () => {
    server.use(
      http.get(connectionsUrl, () =>
        HttpResponse.json({ items: [{ ...connectionFixture, status: "CONNECTED" }] }),
      ),
      http.get(`${base}/schema`, () =>
        HttpResponse.json({
          connectionId: connectionFixture.id,
          snapshot: {
            id: "0190c2b6-0000-7000-8000-00000000b001",
            discoveredAt: new Date().toISOString(),
            entityCount: 5,
            relationshipCount: 3,
            truncated: false,
          },
          recentChanges: { since: new Date().toISOString(), total: 0, breaking: 0 },
        }),
      ),
    );
    renderAppAt(inWorkspace());

    const guide = await screen.findByRole("region", { name: "Get started" });
    await waitFor(() => {
      expect(within(guide).getByRole("progressbar")).toHaveAttribute("aria-valuenow", "75");
    });
    expect(within(guide).getByRole("link", { name: "Start exploring" })).toBeInTheDocument();
  });
});

describe("sign-in pages", () => {
  it("pair the form with what DBMind does", async () => {
    server.resetHandlers(); // signed out
    renderAppAt("/login");

    expect(await screen.findByRole("heading", { name: "Sign in" })).toBeInTheDocument();
    expect(screen.getByText("Understand every database you run.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Show password" })).toBeInTheDocument();
  });
});
