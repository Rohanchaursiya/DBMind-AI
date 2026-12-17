import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { RouterProvider } from "@tanstack/react-router";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { createTestRouter } from "./router";

function renderAt(path: string) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={createTestRouter(queryClient, path)} />
    </QueryClientProvider>,
  );
}

describe("App shell", () => {
  it("renders the sidebar and the current module", async () => {
    renderAt("/schema");

    expect(await screen.findByRole("heading", { name: "Schema Explorer" })).toBeInTheDocument();
    expect(screen.getByRole("navigation", { name: "Main" })).toBeInTheDocument();
    expect(await screen.findByText("API 0.1.0-test")).toBeInTheDocument();
  });

  it("navigates between modules", async () => {
    renderAt("/");
    await screen.findByRole("heading", { name: "Overview" });

    await userEvent.click(screen.getByRole("link", { name: "Documentation" }));

    expect(await screen.findByRole("heading", { name: "Documentation" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Documentation" })).toHaveAttribute("data-status", "active");
  });

  it("shows a not-found page for unknown paths", async () => {
    renderAt("/does-not-exist");
    expect(await screen.findByRole("heading", { name: "Page not found" })).toBeInTheDocument();
  });
});
