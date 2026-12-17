import {
  Button,
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@dbmind/ui";
import { Check, ChevronsUpDown, Plus } from "lucide-react";
import type { Workspace } from "../api/workspaces";

type WorkspaceSwitcherProps = {
  current: Workspace;
  workspaces: readonly Workspace[];
  onSelect: (workspaceId: string) => void;
  onCreate: () => void;
};

export function WorkspaceSwitcher({ current, workspaces, onSelect, onCreate }: WorkspaceSwitcherProps) {
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button
          variant="outline"
          size="sm"
          className="max-w-64 justify-between gap-2"
          aria-label="Switch workspace"
        >
          <span className="truncate">{current.name}</span>
          <ChevronsUpDown aria-hidden className="text-muted-foreground" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start">
        <DropdownMenuLabel className="text-xs text-muted-foreground">Workspaces</DropdownMenuLabel>
        {workspaces.map((workspace) => (
          <DropdownMenuItem
            key={workspace.id}
            onSelect={() => {
              onSelect(workspace.id);
            }}
          >
            <Check aria-hidden className={workspace.id === current.id ? "" : "invisible"} />
            <span className="truncate">{workspace.name}</span>
          </DropdownMenuItem>
        ))}
        <DropdownMenuSeparator />
        <DropdownMenuItem onSelect={onCreate}>
          <Plus aria-hidden /> Create workspace
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
