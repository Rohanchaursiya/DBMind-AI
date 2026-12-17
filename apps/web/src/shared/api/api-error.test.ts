import { describe, expect, it } from "vitest";
import { ApiError } from "./api-error";
import { errorMessage } from "./error-messages";

describe("ApiError", () => {
  it("reads code, detail and field errors from a problem body", () => {
    const error = ApiError.fromResponse(400, {
      title: "Bad Request",
      status: 400,
      code: "validation.failed",
      detail: "Some fields are invalid.",
      errors: [{ field: "name", message: "must not be blank" }],
    });

    expect(error.code).toBe("validation.failed");
    expect(error.message).toBe("Some fields are invalid.");
    expect(error.fieldErrors).toEqual([{ field: "name", message: "must not be blank" }]);
    expect(error.isClientError).toBe(true);
  });

  it("handles bodies that are not problem details", () => {
    const error = ApiError.fromResponse(502, "<html>Bad gateway</html>");

    expect(error.code).toBe("http.502");
    expect(error.isClientError).toBe(false);
  });
});

describe("errorMessage", () => {
  it("prefers a client-side message for known codes", () => {
    expect(errorMessage(new ApiError(401, "auth.unauthenticated", "Sign in to continue."))).toBe(
      "Your session has ended. Please sign in again.",
    );
  });

  it("falls back to the server message, then to a generic one", () => {
    expect(errorMessage(new ApiError(409, "connection.name_taken", "Name already used."))).toBe(
      "Name already used.",
    );
    expect(errorMessage(new Error("boom"))).toBe("Something went wrong. Please try again.");
  });
});
