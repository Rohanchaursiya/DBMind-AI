import { expect, type Page, test } from "@playwright/test";

// The API is not running in these smoke tests; the calls the shell makes are stubbed.
const WORKSPACE_ID = "0190c2b6-0000-7000-8000-0000000000aa";
const workspace = { id: WORKSPACE_ID, name: "E2E", role: "OWNER", createdAt: "2026-12-17T10:00:00Z" };
const unauthenticated = { title: "Unauthorized", status: 401, code: "auth.unauthenticated" };

async function stubMeta(page: Page) {
  await page.route("**/api/v1/meta", (route) =>
    route.fulfill({ json: { version: "0.1.0-e2e", supportedDatabases: ["POSTGRESQL", "MONGODB"] } }),
  );
}

test("app shell loads and navigates between modules", async ({ page }) => {
  await stubMeta(page);
  await page.route("**/api/v1/me", (route) =>
    route.fulfill({
      json: { id: "0190c2b6-0000-7000-8000-000000000001", email: "e2e@example.com", displayName: "E2E User" },
    }),
  );
  await page.route("**/api/v1/workspaces", (route) => route.fulfill({ json: { items: [workspace] } }));
  await page.route(`**/api/v1/workspaces/${WORKSPACE_ID}`, (route) => route.fulfill({ json: workspace }));
  // Every call the shell makes is stubbed: an unstubbed one would reach a real API (if running),
  // get 401 for this fake user, and correctly end the session.
  await page.route(`**/api/v1/workspaces/${WORKSPACE_ID}/connections`, (route) =>
    route.fulfill({ json: { items: [] } }),
  );

  await page.goto("/");
  await expect(page).toHaveURL(new RegExp(`/w/${WORKSPACE_ID}$`));
  await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();
  await expect(page.getByText("API 0.1.0-e2e")).toBeVisible();

  await page.getByRole("link", { name: "Schema Explorer" }).click();

  await expect(page).toHaveURL(new RegExp(`/w/${WORKSPACE_ID}/schema$`));
  await expect(page.getByRole("heading", { name: "Schema Explorer" })).toBeVisible();

  // The command palette jumps anywhere from the keyboard
  await page.keyboard.press("ControlOrMeta+k");
  await page.getByRole("combobox").fill("usage");
  await page.keyboard.press("Enter");
  await expect(page).toHaveURL(new RegExp(`/w/${WORKSPACE_ID}/usage$`));
  await expect(page.getByText("Coming in Phase 2")).toBeVisible();

  // The sidebar collapses to an icon rail and stays collapsed after a reload
  await page.getByRole("button", { name: "Collapse sidebar" }).click();
  await page.reload();
  await expect(page.getByRole("button", { name: "Expand sidebar" })).toBeVisible();
  await expect(page.getByRole("link", { name: "Overview" })).toBeVisible();
});

test("signed-out visitors are sent to sign-in", async ({ page }) => {
  await stubMeta(page);
  await page.route("**/api/v1/me", (route) => route.fulfill({ status: 401, json: unauthenticated }));
  await page.route("**/api/v1/auth/refresh", (route) =>
    route.fulfill({ status: 401, json: { ...unauthenticated, code: "auth.session_expired" } }),
  );

  await page.goto(`/w/${WORKSPACE_ID}/schema`);

  await expect(page.getByRole("heading", { name: "Sign in" })).toBeVisible();
  await expect(page).toHaveURL(/\/login\?redirect=%2Fw%2F.+%2Fschema$/);
});

test("the theme follows the system, then the user's choice, from the first paint", async ({ page }) => {
  await stubMeta(page);
  await page.route("**/api/v1/me", (route) => route.fulfill({ status: 401, json: unauthenticated }));
  await page.route("**/api/v1/auth/refresh", (route) =>
    route.fulfill({ status: 401, json: { ...unauthenticated, code: "auth.session_expired" } }),
  );
  await page.emulateMedia({ colorScheme: "dark" });
  // Records the theme class as soon as the page is parsed, before the app has loaded.
  await page.addInitScript(() => {
    document.addEventListener("DOMContentLoaded", () => {
      (window as unknown as { firstPaintDark: boolean }).firstPaintDark =
        document.documentElement.classList.contains("dark");
    });
  });
  const firstPaintDark = () =>
    page.evaluate(() => (window as unknown as { firstPaintDark: boolean }).firstPaintDark);

  await page.goto("/login");
  expect(await firstPaintDark()).toBe(true); // the system prefers dark
  await page.getByRole("button", { name: "Switch to light theme" }).click();
  await expect(page.locator("html")).not.toHaveClass(/dark/);

  await page.reload();
  expect(await firstPaintDark()).toBe(false); // the choice wins over the system, with no flash
  await expect(page.getByRole("button", { name: "Switch to dark theme" })).toBeVisible();
});
