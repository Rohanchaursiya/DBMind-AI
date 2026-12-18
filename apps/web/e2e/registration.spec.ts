import { expect, test } from "@playwright/test";
import { execSync } from "node:child_process";
import { linkIn, waitForEmail } from "./support/mailpit";

// Runs against the real API and Mailpit: `make infra-up`, start the API, then
// `E2E_FULL_STACK=1 pnpm test:e2e`. CI starts them before running this.
test.skip(!process.env.E2E_FULL_STACK, "needs the API and Mailpit running");

const PASSWORD = "correct horse battery";

/** Runs SQL as the sample database's owner (the app itself only ever has read access). */
function sampleShopSql(sql: string) {
  execSync(
    `docker compose -f ../../infra/docker/compose.yml exec -T sample-postgres psql -U admin -d shop -c "${sql}"`,
  );
}

test("a new user signs up, confirms, creates a workspace, connects, tests and discovers explores and tracks changes in Postgres and MongoDB, signs out and resets their password", async ({
  page,
}) => {
  const email = `e2e-${String(Date.now())}@example.com`;

  // Sign up
  await page.goto("/register");
  await page.getByLabel("Name").fill("Playwright User");
  await page.getByLabel("Work email").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page.getByRole("heading", { name: "Check your email" })).toBeVisible();

  // Signing in before confirming is refused and leads back to the email step
  await page.goto("/login");
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page.getByRole("heading", { name: "Check your email" })).toBeVisible();

  // Confirm through the emailed link (opened on the server under test)
  const link = new URL(linkIn(await waitForEmail(email, "Confirm your email for DBMind AI")));
  await page.goto(link.pathname + link.search);
  await page.getByRole("button", { name: "Confirm email" }).click();
  await expect(page.getByRole("heading", { name: "Email confirmed" })).toBeVisible();

  // Sign in: a new user first creates their workspace
  await page.getByRole("link", { name: "Sign in" }).click();
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page.getByRole("heading", { name: "Create your first workspace" })).toBeVisible();
  await page.getByLabel("Workspace name").fill("E2E Payments");
  await page.getByRole("button", { name: "Create workspace" }).click();
  await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Switch workspace" })).toHaveText("E2E Payments");
  await expect(page).toHaveURL(/\/w\/[0-9a-f-]+$/);

  // Connect the sample database (stored now, tested in a later release)
  await page.getByRole("button", { name: "Connect a database" }).click();
  await page.getByLabel("Name", { exact: true }).fill("Sample shop");
  await page.getByLabel("Host").fill("sample-postgres");
  await page.getByLabel("Database", { exact: true }).fill("shop");
  await page.getByLabel("Username").fill("dbmind_reader");
  await page.getByLabel("Password", { exact: true }).fill("reader");
  await page.getByLabel("Require TLS").uncheck();
  await page.getByRole("button", { name: "Add connection" }).click();
  await expect(page.getByRole("link", { name: "Sample shop" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Select database" })).toContainText("Sample shop");

  // Test it for real: the API connects to the sample database with the read-only account
  await page.getByRole("link", { name: "Sample shop" }).click();
  await page.getByRole("button", { name: "Test now" }).click();
  await expect(page.getByText(/Connected to version 17/)).toBeVisible({ timeout: 20_000 });
  await expect(page.getByRole("list", { name: "What DBMind can do" })).toContainText("Read query statistics");

  // Adding the connection queued a discovery; the collector reads the structure in the background
  await expect(page.getByText("Found 5 tables, views and collections.", { exact: false })).toBeVisible({
    timeout: 30_000,
  });
  await expect(page.getByText("After the connection was added", { exact: false })).toBeVisible();

  // Overview: statistics read with the discovery, next to structure and health
  await page.getByRole("link", { name: "Overview" }).click();
  await expect(page.getByText("Sample shop · PostgreSQL 17")).toBeVisible();
  await expect(page.getByRole("region", { name: "Database size" })).toContainText(/\d+(\.\d)? (KB|MB)/);
  await expect(page.getByRole("region", { name: "Server uptime" })).not.toContainText("Not available");
  await expect(page.getByRole("region", { name: "Structure" })).toContainText(
    "Tables, views and collections5",
  );
  await expect(page.getByRole("region", { name: "Connection", exact: true })).toContainText("Connected");

  // MongoDB: the structure is inferred from sampled documents
  await page.getByRole("link", { name: "Database Connections" }).click();
  await page.getByRole("link", { name: "Add connection" }).click();
  await page.getByRole("radio", { name: "MongoDB" }).check();
  await page.getByLabel("Name", { exact: true }).fill("Sample events");
  await page
    .getByLabel("Connection string")
    .fill("mongodb://dbmind_reader:reader@sample-mongo:27017/?authSource=admin");
  await page.getByLabel("Database", { exact: true }).fill("shop");
  await page.getByRole("button", { name: "Add connection" }).click();
  await page.getByRole("link", { name: "Sample events" }).click();
  await expect(page.getByText("Found 2 tables, views and collections.", { exact: false })).toBeVisible({
    timeout: 30_000,
  });

  // Schema Explorer: the Postgres diagram with its foreign keys
  await page.getByRole("button", { name: "Select database" }).click();
  await page.getByRole("menuitem", { name: /Sample shop/ }).click();
  await page.getByRole("link", { name: "Schema Explorer" }).click();
  await expect(page.getByTestId("entity-node-orders")).toBeVisible({ timeout: 15_000 });
  await expect(page.getByTestId("entity-node-order_items")).toBeVisible();
  await expect(page.locator(".edge-confirmed")).toHaveCount(3); // orders->customers, order_items->orders/products
  await page
    .getByRole("list", { name: "Entities" })
    .getByRole("button", { name: /^orders/ })
    .click();
  const details = page.getByRole("region", { name: "Details of orders" });
  await expect(details.getByText("customer_id").first()).toBeVisible();
  await expect(details.getByText("foreign key").first()).toBeVisible();
  const download = page.waitForEvent("download");
  await page.getByRole("button", { name: "Export" }).click();
  await page.getByRole("menuitem", { name: "PNG image" }).click();
  expect((await download).suggestedFilename()).toBe("Sample shop-diagram.png");

  // ...and the MongoDB diagram, where the reference is inferred and drawn dashed
  await page.getByRole("button", { name: "Select database" }).click();
  await page.getByRole("menuitem", { name: /Sample events/ }).click();
  await expect(page.getByTestId("entity-node-users")).toBeVisible({ timeout: 15_000 });
  await expect(page.locator(".edge-inferred")).toHaveCount(1);
  await expect(page.getByText("inferred · 100%")).toBeVisible();

  // Change history: alter the real sample database, rediscover, and see the change listed
  const column = `e2e_${String(Date.now())}`;
  sampleShopSql(`ALTER TABLE customers ADD COLUMN ${column} text`);
  try {
    await page.getByRole("link", { name: "Database Connections" }).click();
    await page.getByRole("link", { name: "Sample shop" }).click();
    await page.getByRole("button", { name: "Rediscover" }).click();
    // Wait for this run, not the earlier automatic one: its trigger label tells them apart
    await expect(page.getByText(/Started by hand/)).toBeVisible();
    await expect(page.getByText("The structure changed since the previous run.")).toBeVisible({
      timeout: 30_000,
    });
    await page.getByRole("button", { name: "Select database" }).click();
    await page.getByRole("menuitem", { name: /Sample shop/ }).click();
    await page.getByRole("link", { name: "Schema Explorer" }).click();
    await page.getByRole("tab", { name: "Changes" }).click();
    await expect(page.getByText(`Field ${column} added`, { exact: false })).toBeVisible();
  } finally {
    sampleShopSql(`ALTER TABLE customers DROP COLUMN IF EXISTS ${column}`);
  }
  await expect(page.getByRole("button", { name: "Account menu for Playwright User" })).toBeVisible();

  // The session survives a reload (cookies, not memory)
  await page.reload();
  await expect(page.getByRole("button", { name: "Account menu for Playwright User" })).toBeVisible();

  // Sign out
  await page.getByRole("button", { name: "Account menu for Playwright User" }).click();
  await page.getByRole("menuitem", { name: "Sign out" }).click();
  await expect(page.getByRole("heading", { name: "Sign in" })).toBeVisible();
  await page.goto("/");
  await expect(page).toHaveURL(/\/login/);

  // Forgot password
  const NEW_PASSWORD = "a brand new passphrase";
  await page.getByRole("link", { name: "Forgot password?" }).click();
  await page.getByLabel("Email").fill(email);
  await page.getByRole("button", { name: "Send reset link" }).click();
  await expect(page.getByText(`If an account exists for ${email}`)).toBeVisible();

  const resetLink = new URL(linkIn(await waitForEmail(email, "Reset your DBMind AI password")));
  await page.goto(resetLink.pathname + resetLink.search);
  await page.getByLabel("New password", { exact: true }).fill(NEW_PASSWORD);
  await page.getByLabel("Confirm new password").fill(NEW_PASSWORD);
  await page.getByRole("button", { name: "Change password" }).click();
  await expect(page.getByRole("heading", { name: "Password changed" })).toBeVisible();

  // The old password no longer works; the new one does
  await page.getByRole("link", { name: "Sign in" }).click();
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page.getByRole("alert")).toContainText("The email or password is incorrect.");
  await page.getByLabel("Password", { exact: true }).fill(NEW_PASSWORD);
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page.getByRole("button", { name: "Account menu for Playwright User" })).toBeVisible();
});
