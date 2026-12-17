import { notFound, redirect } from "@tanstack/react-router";
import { fetchCurrentUser } from "@/features/auth";
import {
  fetchWorkspace,
  fetchWorkspaces,
  preferredWorkspace,
  rememberWorkspace,
} from "@/features/workspaces";
import type { RouterContext } from "./root";

type GuardArgs = { context: RouterContext; location: { href: string } };

/* eslint-disable @typescript-eslint/only-throw-error -- TanStack Router redirects and notFound are thrown by design */

/** Signed-out visitors go to sign-in, then come back to where they were. */
export async function requireSignedIn({ context, location }: GuardArgs): Promise<void> {
  if (!(await fetchCurrentUser(context.queryClient))) {
    throw redirect({ to: "/login", search: { redirect: location.href } });
  }
}

/** Sign-in and sign-up make no sense with a session; go to the app instead. */
export async function redirectIfSignedIn({ context }: GuardArgs): Promise<void> {
  if (await fetchCurrentUser(context.queryClient)) {
    throw redirect({ to: "/" });
  }
}

/** "/" opens the last used workspace, or asks for a first one. */
export async function openPreferredWorkspace(args: GuardArgs): Promise<never> {
  await requireSignedIn(args);
  const workspace = preferredWorkspace(await fetchWorkspaces(args.context.queryClient));
  if (!workspace) {
    throw redirect({ to: "/workspaces/new" });
  }
  throw redirect({ to: "/w/$workspaceId", params: { workspaceId: workspace.id } });
}

/** The workspace in the URL must exist and include the user; otherwise it is "not found". */
export async function requireWorkspace(args: GuardArgs & { params: { workspaceId: string } }): Promise<void> {
  await requireSignedIn(args);
  if (!(await fetchWorkspace(args.context.queryClient, args.params.workspaceId))) {
    throw notFound();
  }
  rememberWorkspace(args.params.workspaceId);
}
