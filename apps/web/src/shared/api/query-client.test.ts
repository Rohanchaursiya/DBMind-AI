import { describe, expect, it, vi } from "vitest";
import { ApiError } from "./api-error";
import { createQueryClient } from "./query-client";

const sessionEnded = new ApiError(401, "auth.session_expired", "Your session has ended.");

describe("createQueryClient", () => {
  it("reports a lost session from a query that needs one", async () => {
    const onSessionEnded = vi.fn();
    const client = createQueryClient({ onSessionEnded });

    await client
      .query({ queryKey: ["x"], queryFn: () => Promise.reject(sessionEnded) })
      .catch(() => undefined);

    expect(onSessionEnded).toHaveBeenCalledOnce();
  });

  it("ignores 401s from queries that allow anonymous users", async () => {
    const onSessionEnded = vi.fn();
    const client = createQueryClient({ onSessionEnded });

    await client
      .query({
        queryKey: ["me"],
        queryFn: () => Promise.reject(sessionEnded),
        meta: { allowAnonymous: true },
      })
      .catch(() => undefined);

    expect(onSessionEnded).not.toHaveBeenCalled();
  });

  it("does not treat wrong credentials as a lost session", async () => {
    const onSessionEnded = vi.fn();
    const client = createQueryClient({ onSessionEnded });
    const mutation = client.getMutationCache().build(client, {
      mutationFn: () => Promise.reject(new ApiError(401, "auth.invalid_credentials", "Wrong.")),
      meta: { handlesError: true },
    });

    await mutation.execute(undefined).catch(() => undefined);

    expect(onSessionEnded).not.toHaveBeenCalled();
  });
});
