import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { fixtures, inWorkspace, problem, signedIn } from "@/shared/test/handlers";
import { renderAppAt } from "@/shared/test/render-app";
import { server } from "@/shared/test/server";

async function signIn(email = "ann@example.com", password = "correct horse battery") {
  const user = userEvent.setup();
  await user.type(await screen.findByLabelText("Email"), email);
  await user.type(screen.getByLabelText("Password"), password);
  await user.click(screen.getByRole("button", { name: "Sign in" }));
}

describe("sign in", () => {
  it("signs in and continues to the page the user wanted", async () => {
    // After the login call, /me answers as signed in.
    server.use(
      http.post("*/api/v1/auth/login", () => {
        server.use(...signedIn);
        return HttpResponse.json(fixtures.user);
      }),
    );
    const { router } = renderAppAt(`/login?redirect=${encodeURIComponent(inWorkspace("/schema"))}`);

    await signIn();

    expect(await screen.findByRole("heading", { name: "Schema Explorer" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe(inWorkspace("/schema"));
  });

  it("ignores redirects to other sites", async () => {
    server.use(
      http.post("*/api/v1/auth/login", () => {
        server.use(...signedIn);
        return HttpResponse.json(fixtures.user);
      }),
    );
    const { router } = renderAppAt("/login?redirect=https%3A%2F%2Fevil.example");

    await signIn();

    // "/" then opens the user's workspace: never the other site.
    await waitFor(() => {
      expect(router.state.location.pathname).toBe(inWorkspace());
    });
  });

  it("shows the server's message for wrong credentials", async () => {
    server.use(
      http.post("*/api/v1/auth/login", () =>
        problem(401, "auth.invalid_credentials", "The email or password is incorrect."),
      ),
    );
    renderAppAt("/login");

    await signIn("ann@example.com", "wrong password");

    expect(await screen.findByRole("alert")).toHaveTextContent("The email or password is incorrect.");
  });

  it("sends unconfirmed accounts to the check-your-email page", async () => {
    server.use(
      http.post("*/api/v1/auth/login", () =>
        problem(403, "auth.email_not_verified", "Confirm your email address before signing in."),
      ),
    );
    const { router } = renderAppAt("/login");

    await signIn();

    expect(await screen.findByRole("heading", { name: "Check your email" })).toBeInTheDocument();
    expect(router.state.location.search).toEqual({ email: "ann@example.com" });
  });

  it("skips the sign-in page when already signed in", async () => {
    server.use(...signedIn);
    const { router } = renderAppAt("/login");

    await screen.findByRole("heading", { name: "Overview" });
    expect(router.state.location.pathname).toBe(inWorkspace());
  });
});

describe("sign out", () => {
  it("signs out from the account menu", async () => {
    server.use(
      ...signedIn,
      http.post("*/api/v1/auth/logout", () => {
        server.use(http.get("*/api/v1/me", () => problem(401, "auth.unauthenticated")));
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    const { router } = renderAppAt("/");

    await user.click(await screen.findByRole("button", { name: "Account menu for Ann Lee" }));
    await user.click(await screen.findByRole("menuitem", { name: "Sign out" }));

    expect(await screen.findByRole("heading", { name: "Sign in" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/login");
  });
});
