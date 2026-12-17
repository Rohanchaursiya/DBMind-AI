import {
  Button,
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@dbmind/ui";
import { Check, ChevronsUpDown, Database, Plus, Settings2 } from "lucide-react";
import type { Connection } from "../api/connections";
import { DATABASE_LABELS, ENVIRONMENT_LABELS } from "../model/labels";

type DatabaseSelectorProps = {
  connections: readonly Connection[];
  selectedId?: string | undefined;
  onSelect: (connectionId: string) => void;
  onManage: () => void;
  onAdd: () => void;
  canAdd: boolean;
};

/** Chooses which database every module shows. */
export function DatabaseSelector({
  connections,
  selectedId,
  onSelect,
  onManage,
  onAdd,
  canAdd,
}: DatabaseSelectorProps) {
  if (connections.length === 0) {
    return canAdd ? (
      <Button variant="outline" size="sm" onClick={onAdd}>
        <Plus aria-hidden /> Connect a database
      </Button>
    ) : (
      <span className="text-sm text-muted-foreground">No database connected</span>
    );
  }
  const selected = connections.find((connection) => connection.id === selectedId);
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button
          variant="outline"
          size="sm"
          className="max-w-72 justify-between gap-2"
          aria-label="Select database"
        >
          <Database aria-hidden className="text-muted-foreground" />
          <span className="truncate">
            {selected
              ? `${selected.name} · ${ENVIRONMENT_LABELS[selected.environment]}`
              : "Select a database"}
          </span>
          <ChevronsUpDown aria-hidden className="text-muted-foreground" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start" className="min-w-64">
        <DropdownMenuLabel className="text-xs text-muted-foreground">Databases</DropdownMenuLabel>
        {connections.map((connection) => (
          <DropdownMenuItem
            key={connection.id}
            onSelect={() => {
              onSelect(connection.id);
            }}
          >
            <Check aria-hidden className={connection.id === selectedId ? "" : "invisible"} />
            <span className="grid">
              <span className="truncate">{connection.name}</span>
              <span className="text-xs text-muted-foreground">
                {DATABASE_LABELS[connection.type]} · {ENVIRONMENT_LABELS[connection.environment]}
              </span>
            </span>
          </DropdownMenuItem>
        ))}
        <DropdownMenuSeparator />
        <DropdownMenuItem onSelect={onManage}>
          <Settings2 aria-hidden /> Manage connections
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
