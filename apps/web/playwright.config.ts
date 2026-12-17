import { defineConfig, devices } from "@playwright/test";

// Set E2E_BASE_URL to test an app that is already running (e.g. your own `pnpm dev`);
// otherwise Playwright starts a dev server on its own port.
const externalBaseUrl = process.env.E2E_BASE_URL;
const port = 5174;

export default defineConfig({
  testDir: "./e2e",
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? "github" : "list",
  use: {
    baseURL: externalBaseUrl ?? `http://localhost:${port}`,
    trace: "on-first-retry",
  },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } }],
  ...(externalBaseUrl
    ? {}
    : {
        webServer: {
          command: `pnpm exec vite --port ${port} --strictPort`,
          url: `http://localhost:${port}`,
          reuseExistingServer: !process.env.CI,
        },
      }),
});
