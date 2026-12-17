import { redirect } from "@tanstack/react-router";
import { fetchCurrentUser } from "@/features/auth";
import type { RouterContext } from "./root";

type GuardArgs = { context: RouterContext; location: { href: string } };

/** Signed-out visitors go to sign-in, then come back to where they were. */
export async function requireSignedIn({ context, location }: GuardArgs): Promise<void> {
  if (!(await fetchCurrentUser(context.queryClient))) {
    // eslint-disable-next-line @typescript-eslint/only-throw-error -- TanStack Router's redirect is thrown by design
    throw redirect({ to: "/login", search: { redirect: location.href } });
  }
}

/** Sign-in and sign-up make no sense with a session; go to the app instead. */
export async function redirectIfSignedIn({ context }: GuardArgs): Promise<void> {
  if (await fetchCurrentUser(context.queryClient)) {
    // eslint-disable-next-line @typescript-eslint/only-throw-error -- TanStack Router's redirect is thrown by design
    throw redirect({ to: "/" });
  }
}
