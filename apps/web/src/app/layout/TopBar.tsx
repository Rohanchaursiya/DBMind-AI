import { Badge } from "@dbmind/ui";

/** Workspace, database and date-range selectors arrive with the workspaces and connections features. */
export function TopBar() {
  return (
    <header className="flex h-14 items-center gap-3 border-b bg-surface px-6">
      <Badge>No database connected</Badge>
    </header>
  );
}
