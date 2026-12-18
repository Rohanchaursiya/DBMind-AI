import { useSyncExternalStore } from "react";

const RECENT_KEY = "dbmind.palette.recent";
const MAX_RECENT = 5;

const listeners = new Set<() => void>();
let open = false;

function emit() {
  listeners.forEach((listener) => {
    listener();
  });
}

export function setCommandPaletteOpen(next: boolean) {
  if (open === next) return;
  open = next;
  emit();
}

export function toggleCommandPalette() {
  setCommandPaletteOpen(!open);
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useCommandPaletteOpen(): boolean {
  return useSyncExternalStore(
    subscribe,
    () => open,
    () => open,
  );
}

/** Ids of the commands chosen last, newest first; shown before typing. */
export function recentCommandIds(): string[] {
  try {
    const value: unknown = JSON.parse(localStorage.getItem(RECENT_KEY) ?? "[]");
    return Array.isArray(value) ? value.filter((id): id is string => typeof id === "string") : [];
  } catch {
    return [];
  }
}

export function rememberCommand(id: string) {
  try {
    const next = [id, ...recentCommandIds().filter((candidate) => candidate !== id)].slice(0, MAX_RECENT);
    localStorage.setItem(RECENT_KEY, JSON.stringify(next));
  } catch {
    // not remembered
  }
}
