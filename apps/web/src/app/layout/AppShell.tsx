import { TooltipProvider } from "@dbmind/ui";
import { Outlet } from "@tanstack/react-router";
import { useEffect } from "react";
import { toggleCommandPalette } from "@/features/command-palette";
import { toggleSidebar } from "@/shared/preferences/sidebar";
import { AppCommandPalette } from "./AppCommandPalette";
import { AppSidebar } from "./AppSidebar";
import { TopBar } from "./TopBar";

/** ⌘K (Ctrl+K) opens the command palette, ⌘B (Ctrl+B) collapses the sidebar, from anywhere. */
function useShortcuts() {
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (!(event.metaKey || event.ctrlKey) || event.altKey || event.shiftKey) return;
      const key = event.key.toLowerCase();
      if (key === "k") {
        event.preventDefault();
        toggleCommandPalette();
      } else if (key === "b") {
        event.preventDefault();
        toggleSidebar();
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => {
      window.removeEventListener("keydown", onKeyDown);
    };
  }, []);
}

export function AppShell() {
  useShortcuts();
  return (
    <TooltipProvider delayDuration={300}>
      <div className="flex h-full">
        <AppSidebar />
        <div className="flex min-w-0 flex-1 flex-col">
          <TopBar />
          <main className="flex-1 overflow-y-auto px-6 py-7 lg:px-8">
            <div className="animate-enter">
              <Outlet />
            </div>
          </main>
        </div>
      </div>
      <AppCommandPalette />
    </TooltipProvider>
  );
}
