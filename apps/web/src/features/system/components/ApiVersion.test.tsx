import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { problem } from "@/shared/test/handlers";
import { renderWithQueryClient } from "@/shared/test/render";
import { server } from "@/shared/test/server";
import { http } from "msw";
import { ApiVersion } from "./ApiVersion";

describe("ApiVersion", () => {
  it("loads the version from the API", async () => {
    renderWithQueryClient(<ApiVersion />);
    expect(await screen.findByText("API 0.1.0-test")).toBeInTheDocument();
  });

  it("shows unavailable when the API fails", async () => {
    server.use(http.get("*/api/v1/meta", () => problem(500, "internal.error")));

    renderWithQueryClient(<ApiVersion />);

    expect(await screen.findByText("API unavailable")).toBeInTheDocument();
  });
});
