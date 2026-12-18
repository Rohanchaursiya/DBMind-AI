import { useSyncExternalStore } from "react";

const listeners = new Set<() => void>();
const exploredKey = (workspaceId: string) => `dbmind.onboarding.${workspaceId}.explored`;
const dismissedKey = (workspaceId: string) => `dbmind.onboarding.${workspaceId}.dismissed`;

function read(key: string): boolean {
  try {
    return localStorage.getItem(key) === "true";
  } catch {
    return false;
  }
}

function write(key: string) {
  try {
    if (localStorage.getItem(key) === "true") return;
    localStorage.setItem(key, "true");
  } catch {
    return;
  }
  listeners.forEach((listener) => {
    listener();
  });
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** Schema Explorer was opened with a discovered schema in this workspace (the last setup step). */
export function markSchemaExplored(workspaceId: string) {
  write(exploredKey(workspaceId));
}

export function dismissOnboarding(workspaceId: string) {
  write(dismissedKey(workspaceId));
}

export function useOnboardingFlags(workspaceId: string): { explored: boolean; dismissed: boolean } {
  const explored = useSyncExternalStore(subscribe, () => read(exploredKey(workspaceId)));
  const dismissed = useSyncExternalStore(subscribe, () => read(dismissedKey(workspaceId)));
  return { explored, dismissed };
}
