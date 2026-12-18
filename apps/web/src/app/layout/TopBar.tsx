import { ThemeToggle } from "@dbmind/ui";
import { useNavigate } from "@tanstack/react-router";
import { AccountMenu } from "@/features/auth";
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
    <header className="flex h-14 items-center gap-3 border-b bg-surface px-6">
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
      <div className="ml-auto flex items-center gap-2">
        <ThemeToggle theme={theme} onToggle={toggleTheme} />
        <AccountMenu onSignedOut={() => void navigate({ to: "/login" })} />
      </div>
    </header>
  );
}
