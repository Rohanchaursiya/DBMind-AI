import { ApiError } from "@/shared/api/api-error";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { RegisterForm } from "./RegisterForm";

async function fillAndSubmit(values: { name?: string; email?: string; password?: string }) {
  const user = userEvent.setup();
  if (values.name) await user.type(screen.getByLabelText("Name"), values.name);
  if (values.email) await user.type(screen.getByLabelText("Work email"), values.email);
  if (values.password) await user.type(screen.getByLabelText("Password"), values.password);
  await user.click(screen.getByRole("button", { name: "Create account" }));
}

describe("RegisterForm", () => {
  it("validates before submitting", async () => {
    const onSubmit = vi.fn();
    render(<RegisterForm onSubmit={onSubmit} />);

    await fillAndSubmit({ email: "not-an-email", password: "short" });

    expect(await screen.findByText("Enter your name.")).toBeInTheDocument();
    expect(screen.getByText("Enter a valid email address.")).toBeInTheDocument();
    expect(screen.getByText("Use at least 12 characters.")).toBeInTheDocument();
    expect(screen.getByLabelText("Password")).toHaveAttribute("aria-invalid", "true");
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it("submits valid values", async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<RegisterForm onSubmit={onSubmit} />);

    await fillAndSubmit({ name: "Ann", email: "ann@example.com", password: "correct horse battery" });

    expect(onSubmit).toHaveBeenCalledWith({
      displayName: "Ann",
      email: "ann@example.com",
      password: "correct horse battery",
    });
  });

  it("shows server field errors next to their field", async () => {
    const onSubmit = vi
      .fn()
      .mockRejectedValue(
        new ApiError(422, "auth.weak_password", "Weak.", [
          { field: "password", message: "Your password must not contain your email address." },
        ]),
      );
    render(<RegisterForm onSubmit={onSubmit} />);

    await fillAndSubmit({ name: "Ann", email: "ann@example.com", password: "ann@example.com!!" });

    expect(await screen.findByText("Your password must not contain your email address.")).toBeInTheDocument();
  });

  it("shows other server errors above the form", async () => {
    const onSubmit = vi.fn().mockRejectedValue(ApiError.network());
    render(<RegisterForm onSubmit={onSubmit} />);

    await fillAndSubmit({ name: "Ann", email: "ann@example.com", password: "correct horse battery" });

    expect(await screen.findByRole("alert")).toHaveTextContent("Cannot reach the server.");
  });
});
