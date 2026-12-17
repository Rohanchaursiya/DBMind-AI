import { Badge } from "@dbmind/ui";
import { useNavigate } from "@tanstack/react-router";
import { AccountMenu } from "@/features/auth";

/** Workspace, database and date-range selectors arrive with the workspaces and connections features. */
export function TopBar() {
  const navigate = useNavigate();
  return (
    <header className="flex h-14 items-center gap-3 border-b bg-surface px-6">
      <Badge>No database connected</Badge>
      <div className="ml-auto">
        <AccountMenu onSignedOut={() => void navigate({ to: "/login" })} />
      </div>
    </header>
  );
}
