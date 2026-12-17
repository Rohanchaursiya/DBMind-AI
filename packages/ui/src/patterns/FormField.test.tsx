import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { Input } from "../primitives/Input";
import { FormField } from "./FormField";

describe("FormField", () => {
  it("connects the label to the control", () => {
    render(
      <FormField label="Host">
        <Input />
      </FormField>,
    );
    expect(screen.getByLabelText("Host")).toBeInTheDocument();
  });

  it("marks the control invalid and describes it with the error", () => {
    render(
      <FormField label="Host" description="Hostname or IP" error="Host is required.">
        <Input />
      </FormField>,
    );

    const input = screen.getByLabelText("Host");
    expect(input).toHaveAttribute("aria-invalid", "true");
    expect(input).toHaveAccessibleDescription("Hostname or IP Host is required.");
    expect(screen.getByRole("alert")).toHaveTextContent("Host is required.");
  });

  it("leaves a valid control unmarked", () => {
    render(
      <FormField label="Host">
        <Input />
      </FormField>,
    );
    expect(screen.getByLabelText("Host")).not.toHaveAttribute("aria-invalid");
  });
});
