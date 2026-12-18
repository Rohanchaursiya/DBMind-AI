import { Kbd, ThemeToggle } from "@dbmind/ui";
import { useNavigate } from "@tanstack/react-router";
import { Search } from "lucide-react";
import { AccountMenu } from "@/features/auth";
import { setCommandPaletteOpen } from "@/features/command-palette";
import { CurrentDatabaseSelector } from "@/features/connections";
import { CurrentWorkspaceSwitcher, useCanManageWorkspace } from "@/features/workspaces";
import { useTheme } from "@/shared/theme";
import { workspaceLayoutRoute } from "../routes/root";

export function TopBar() {
  const navigate = useNavigate();
  const { workspaceId } = workspaceLayoutRoute.useParams();
  const { db } = workspaceLayoutRoute.useSearch();
  const canManage = useCanManageWorkspace(workspaceId);
  const { theme, toggleTheme } = useTheme();
  return (
    <header className="sticky top-0 z-30 flex h-14 items-center gap-3 border-b bg-surface/80 px-6 backdrop-blur-md lg:px-8">
      <CurrentWorkspaceSwitcher
        workspaceId={workspaceId}
        onSelect={(id) => void navigate({ to: "/w/$workspaceId", params: { workspaceId: id } })}
        onCreate={() => void navigate({ to: "/workspaces/new" })}
      />
      <span aria-hidden className="text-muted-foreground">
        /
      </span>
      <CurrentDatabaseSelector
        workspaceId={workspaceId}
        selectedId={db}
        canAdd={canManage}
        onSelect={(connectionId) =>
          // Page state such as a selected entity belongs to the previous database: start fresh
          void navigate({ to: ".", search: { db: connectionId } })
        }
        onManage={() =>
          void navigate({ to: "/w/$workspaceId/connections", params: { workspaceId }, search: true })
        }
        onAdd={() => void navigate({ to: "/w/$workspaceId/connections/new", params: { workspaceId } })}
      />
      <button
        type="button"
        onClick={() => {
          setCommandPaletteOpen(true);
        }}
        aria-label="Search or jump to…"
        className="mx-auto flex h-9 shrink-0 items-center gap-2.5 rounded-lg border bg-background/60 px-2.5 text-sm whitespace-nowrap text-muted-foreground shadow-xs transition-colors hover:border-border-strong hover:text-foreground xl:w-full xl:max-w-sm xl:px-3"
      >
        <Search aria-hidden className="size-4" />
        <span className="hidden xl:inline">Search or jump to…</span>
        <span className="ml-auto hidden gap-1 sm:flex" aria-hidden>
          <Kbd>⌘</Kbd>
          <Kbd>K</Kbd>
        </span>
      </button>
      <div className="flex items-center gap-2">
        <ThemeToggle theme={theme} onToggle={toggleTheme} />
        <AccountMenu onSignedOut={() => void navigate({ to: "/login" })} />
      </div>
    </header>
  );
}
