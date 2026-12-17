import type { FieldValues, Path, UseFormSetError } from "react-hook-form";
import { ApiError } from "../api/api-error";
import { errorMessage } from "../api/error-messages";

/**
 * Shows a failed submit in a react-hook-form form: server field errors go next to their fields,
 * anything else becomes the form-level ("root") error.
 */
export function applyServerErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fields: readonly Path<T>[],
): void {
  let mapped = false;
  if (error instanceof ApiError) {
    for (const fieldError of error.fieldErrors) {
      const field = fields.find((name) => name === fieldError.field);
      if (field) {
        setError(field, { type: "server", message: fieldError.message });
        mapped = true;
      }
    }
  }
  if (!mapped) {
    setError("root", { type: "server", message: errorMessage(error) });
  }
}
