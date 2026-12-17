import { expect, test } from "@playwright/test";
import { linkIn, waitForEmail } from "./support/mailpit";

// Runs against the real API and Mailpit: `make infra-up`, start the API, then
// `E2E_FULL_STACK=1 pnpm test:e2e`. CI starts them before running this.
test.skip(!process.env.E2E_FULL_STACK, "needs the API and Mailpit running");

test("a new user signs up and confirms their email", async ({ page }) => {
  const email = `e2e-${String(Date.now())}@example.com`;

  await page.goto("/register");
  await page.getByLabel("Name").fill("Playwright User");
  await page.getByLabel("Work email").fill(email);
  await page.getByLabel("Password").fill("correct horse battery");
  await page.getByRole("button", { name: "Create account" }).click();

  await expect(page.getByRole("heading", { name: "Check your email" })).toBeVisible();
  await expect(page.getByText(email)).toBeVisible();

  const verificationLink = linkIn(await waitForEmail(email, "Confirm your email for DBMind AI"));
  // The link points at the configured web URL; open the same path on the server under test.
  const { pathname, search } = new URL(verificationLink);
  await page.goto(pathname + search);
  await page.getByRole("button", { name: "Confirm email" }).click();

  await expect(page.getByRole("heading", { name: "Email confirmed" })).toBeVisible();

  // The link is single-use.
  await page.goto(pathname + search);
  await page.getByRole("button", { name: "Confirm email" }).click();
  await expect(page.getByRole("heading", { name: "This link does not work" })).toBeVisible();
});
