import { expect, test } from "@playwright/test";

test("app shell loads and navigates between modules", async ({ page }) => {
  // The API is not running in this smoke test; stub the calls the shell makes.
  await page.route("**/api/v1/meta", (route) =>
    route.fulfill({ json: { version: "0.1.0-e2e", supportedDatabases: ["POSTGRESQL", "MONGODB"] } }),
  );
  await page.route("**/api/v1/me", (route) =>
    route.fulfill({
      json: { id: "0190c2b6-0000-7000-8000-000000000001", email: "e2e@example.com", displayName: "E2E User" },
    }),
  );

  await page.goto("/");
  await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();
  await expect(page.getByText("API 0.1.0-e2e")).toBeVisible();

  await page.getByRole("link", { name: "Schema Explorer" }).click();

  await expect(page).toHaveURL(/\/schema$/);
  await expect(page.getByRole("heading", { name: "Schema Explorer" })).toBeVisible();
});

test("signed-out visitors are sent to sign-in", async ({ page }) => {
  await page.route("**/api/v1/meta", (route) =>
    route.fulfill({ json: { version: "x", supportedDatabases: [] } }),
  );
  await page.route("**/api/v1/me", (route) =>
    route.fulfill({
      status: 401,
      json: { title: "Unauthorized", status: 401, code: "auth.unauthenticated" },
    }),
  );
  await page.route("**/api/v1/auth/refresh", (route) =>
    route.fulfill({
      status: 401,
      json: { title: "Unauthorized", status: 401, code: "auth.session_expired" },
    }),
  );

  await page.goto("/schema");

  await expect(page.getByRole("heading", { name: "Sign in" })).toBeVisible();
  await expect(page).toHaveURL(/\/login\?redirect=%2Fschema$/);
});
