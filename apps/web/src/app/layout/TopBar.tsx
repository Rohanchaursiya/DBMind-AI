import { Badge } from "@dbmind/ui";
import { useNavigate } from "@tanstack/react-router";
import { AccountMenu } from "@/features/auth";
import { CurrentWorkspaceSwitcher } from "@/features/workspaces";
import { workspaceLayoutRoute } from "../routes/root";

/** The database and date-range selectors arrive with the connections feature. */
export function TopBar() {
  const navigate = useNavigate();
  const { workspaceId } = workspaceLayoutRoute.useParams();
  return (
    <header className="flex h-14 items-center gap-3 border-b bg-surface px-6">
      <CurrentWorkspaceSwitcher
        workspaceId={workspaceId}
        onSelect={(id) => void navigate({ to: "/w/$workspaceId", params: { workspaceId: id } })}
        onCreate={() => void navigate({ to: "/workspaces/new" })}
      />
      <Badge>No database connected</Badge>
      <div className="ml-auto">
        <AccountMenu onSignedOut={() => void navigate({ to: "/login" })} />
      </div>
    </header>
  );
}
