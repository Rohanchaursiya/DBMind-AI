import { useSyncExternalStore } from "react";
import { getTheme, subscribe, type Theme, toggleTheme } from "./theme-store";

/** The current theme, kept in step with the toggle, the operating system and other tabs. */
export function useTheme(): { theme: Theme; toggleTheme: () => void } {
  const theme = useSyncExternalStore(subscribe, getTheme, getTheme);
  return { theme, toggleTheme };
}
