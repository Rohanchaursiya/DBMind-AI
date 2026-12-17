import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http } from "msw";
import { describe, expect, it } from "vitest";
import { problem } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

describe("registration flow", () => {
  it("registers and lands on the check-your-email page", async () => {
    const user = userEvent.setup();
    const { router } = renderAppAt("/register");

    await user.type(await screen.findByLabelText("Name"), "Ann");
    await user.type(screen.getByLabelText("Work email"), "ann@example.com");
    await user.type(screen.getByLabelText("Password"), "correct horse battery");
    await user.click(screen.getByRole("button", { name: "Create account" }));

    expect(await screen.findByRole("heading", { name: "Check your email" })).toBeInTheDocument();
    expect(screen.getByText("ann@example.com")).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/check-email");
    expect(screen.queryByRole("navigation", { name: "Main" })).not.toBeInTheDocument();
  });
});

describe("email verification", () => {
  it("confirms the email when the button is pressed", async () => {
    const user = userEvent.setup();
    renderAppAt("/verify-email?token=abc123");

    await user.click(await screen.findByRole("button", { name: "Confirm email" }));

    expect(await screen.findByRole("heading", { name: "Email confirmed" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Sign in" })).toHaveAttribute("href", "/login");
  });

  it("offers a new link when the token is rejected", async () => {
    server.use(
      http.post("*/api/v1/auth/verify-email", () =>
        problem(422, "auth.verification_token_invalid", "This verification link is invalid or has expired."),
      ),
    );
    const user = userEvent.setup();
    renderAppAt("/verify-email?token=used");

    await user.click(await screen.findByRole("button", { name: "Confirm email" }));

    expect(await screen.findByRole("heading", { name: "This link does not work" })).toBeInTheDocument();
    expect(screen.getByRole("alert")).toHaveTextContent("This verification link is invalid or has expired.");

    await user.type(screen.getByLabelText("Email"), "ann@example.com");
    await user.click(screen.getByRole("button", { name: "Send a new link" }));

    expect(await screen.findByText(/a new link is on its way/)).toBeInTheDocument();
  });

  it("asks for an email when the link has no token", async () => {
    renderAppAt("/verify-email");
    expect(await screen.findByRole("heading", { name: "This link does not work" })).toBeInTheDocument();
  });
});
