import { useSyncExternalStore } from "react";

const KEY = "dbmind.sidebar";
const listeners = new Set<() => void>();

function read(): boolean {
  try {
    return localStorage.getItem(KEY) === "collapsed";
  } catch {
    return false;
  }
}

let collapsed = read();

export function setSidebarCollapsed(next: boolean) {
  collapsed = next;
  try {
    localStorage.setItem(KEY, next ? "collapsed" : "expanded");
  } catch {
    // not remembered, still applied
  }
  listeners.forEach((listener) => {
    listener();
  });
}

export function toggleSidebar() {
  setSidebarCollapsed(!collapsed);
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** Whether the sidebar is collapsed to an icon rail; remembered on this device. */
export function useSidebarCollapsedPreference(): boolean {
  return useSyncExternalStore(
    subscribe,
    () => collapsed,
    () => collapsed,
  );
}

/** Re-reads storage; for tests. */
export function resetSidebarPreference() {
  collapsed = read();
  listeners.forEach((listener) => {
    listener();
  });
}
