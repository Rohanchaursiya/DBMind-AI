import { expect, test } from "@playwright/test";

test("app shell loads and navigates between modules", async ({ page }) => {
  // The API is not running in this smoke test; stub the one call the shell makes.
  await page.route("**/api/v1/meta", (route) =>
    route.fulfill({ json: { version: "0.1.0-e2e", supportedDatabases: ["POSTGRESQL", "MONGODB"] } }),
  );

  await page.goto("/");
  await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();
  await expect(page.getByText("API 0.1.0-e2e")).toBeVisible();

  await page.getByRole("link", { name: "Schema Explorer" }).click();

  await expect(page).toHaveURL(/\/schema$/);
  await expect(page.getByRole("heading", { name: "Schema Explorer" })).toBeVisible();
});
