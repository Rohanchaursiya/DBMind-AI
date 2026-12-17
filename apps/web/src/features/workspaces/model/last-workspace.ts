import type { Workspace } from "../api/workspaces";

const KEY = "dbmind.lastWorkspaceId";

/** Remembers the workspace the user was last in, so "/" can take them back to it. */
export function rememberWorkspace(workspaceId: string): void {
  try {
    localStorage.setItem(KEY, workspaceId);
  } catch {
    // Storage can be unavailable (private mode, quota); the fallback is the first workspace.
  }
}

/** The workspace to open: the last used one if the user still has it, otherwise their first. */
export function preferredWorkspace(workspaces: readonly Workspace[]): Workspace | undefined {
  let lastId: string | null = null;
  try {
    lastId = localStorage.getItem(KEY);
  } catch {
    lastId = null;
  }
  return workspaces.find((workspace) => workspace.id === lastId) ?? workspaces[0];
}
