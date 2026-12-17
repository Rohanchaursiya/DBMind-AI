import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { problem } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

describe("forgot password", () => {
  it("is reachable from sign-in and confirms without revealing whether the account exists", async () => {
    const user = userEvent.setup();
    const { router } = renderAppAt("/login");

    await user.click(await screen.findByRole("link", { name: "Forgot password?" }));
    expect(router.state.location.pathname).toBe("/forgot-password");

    await user.type(await screen.findByLabelText("Email"), "ann@example.com");
    await user.click(screen.getByRole("button", { name: "Send reset link" }));

    expect(await screen.findByText(/If an account exists for ann@example.com/)).toBeInTheDocument();
  });
});

describe("reset password", () => {
  async function chooseNewPassword(password: string, confirmation = password) {
    const user = userEvent.setup();
    await user.type(await screen.findByLabelText("New password"), password);
    await user.type(screen.getByLabelText("Confirm new password"), confirmation);
    await user.click(screen.getByRole("button", { name: "Change password" }));
  }

  it("changes the password with the token from the link", async () => {
    let sent: unknown;
    server.use(
      http.post("*/api/v1/auth/password/reset", async ({ request }) => {
        sent = await request.json();
        return new HttpResponse(null, { status: 204 });
      }),
    );
    renderAppAt("/reset-password?token=abc123");

    await chooseNewPassword("a brand new passphrase");

    expect(await screen.findByRole("heading", { name: "Password changed" })).toBeInTheDocument();
    expect(sent).toEqual({ token: "abc123", password: "a brand new passphrase" });
    expect(screen.getByRole("link", { name: "Sign in" })).toHaveAttribute("href", "/login");
  });

  it("checks that both passwords match", async () => {
    renderAppAt("/reset-password?token=abc123");

    await chooseNewPassword("a brand new passphrase", "a different passphrase");

    expect(await screen.findByText("The passwords do not match.")).toBeInTheDocument();
  });

  it("explains an expired link and offers a new one", async () => {
    server.use(
      http.post("*/api/v1/auth/password/reset", () =>
        problem(422, "auth.reset_token_invalid", "This password reset link is invalid or has expired."),
      ),
    );
    renderAppAt("/reset-password?token=old");

    await chooseNewPassword("a brand new passphrase");

    expect(await screen.findByRole("heading", { name: "This link does not work" })).toBeInTheDocument();
    expect(screen.getByRole("alert")).toHaveTextContent(
      "This password reset link is invalid or has expired.",
    );
    expect(screen.getByRole("link", { name: "Send a new link" })).toHaveAttribute("href", "/forgot-password");
  });

  it("keeps the form when the server rejects the password", async () => {
    server.use(
      http.post("*/api/v1/auth/password/reset", () =>
        problem(422, "auth.weak_password", "Your password must not contain your email address."),
      ),
    );
    renderAppAt("/reset-password?token=abc123");

    await chooseNewPassword("ann@example.com is me");

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Your password must not contain your email address.",
    );
    expect(screen.getByLabelText("New password")).toBeInTheDocument();
  });
});
