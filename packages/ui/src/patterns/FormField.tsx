import { Slot } from "radix-ui";
import { type ReactElement, useId } from "react";
import { cn } from "../lib/cn";
import { Label } from "../primitives/Label";

type FormFieldProps = {
  label: string;
  /** The single form control (Input, Select, ...). It receives id and ARIA attributes automatically. */
  children: ReactElement;
  description?: string | undefined;
  /** Validation message; marks the control invalid and announces the message. */
  error?: string | undefined;
  className?: string;
};

/**
 * Label + control + help/error text, wired together for screen readers. Works with any form
 * library: pass the control as the child and the error message as a prop.
 */
export function FormField({ label, children, description, error, className }: FormFieldProps) {
  const id = useId();
  const descriptionId = `${id}-description`;
  const errorId = `${id}-error`;
  const describedBy = [description && descriptionId, error && errorId].filter(Boolean).join(" ");

  return (
    <div className={cn("grid gap-2", className)}>
      <Label htmlFor={id}>{label}</Label>
      <Slot.Root id={id} aria-invalid={error ? true : undefined} aria-describedby={describedBy || undefined}>
        {children}
      </Slot.Root>
      {description && (
        <p id={descriptionId} className="text-sm text-muted-foreground">
          {description}
        </p>
      )}
      {error && (
        <p id={errorId} role="alert" className="text-sm text-destructive">
          {error}
        </p>
      )}
    </div>
  );
}
