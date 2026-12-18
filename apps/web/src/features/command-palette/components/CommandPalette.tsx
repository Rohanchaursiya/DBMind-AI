import { Dialog, DialogContent, DialogDescription, DialogTitle, Kbd, Spinner } from "@dbmind/ui";
import { Command } from "cmdk";
import type { LucideIcon } from "lucide-react";
import { CornerDownLeft, History, Search } from "lucide-react";
import { type ReactNode, useMemo } from "react";
import { recentCommandIds, rememberCommand } from "../model/palette-store";

export type CommandItem = {
  /** Stable across renders and visits (used for "recent"). */
  id: string;
  label: string;
  group: string;
  icon: LucideIcon;
  /** Extra words that should match, e.g. "dark light" for the theme toggle. */
  keywords?: string[];
  /** Right-aligned detail: a kind, a shortcut, "Soon". */
  hint?: ReactNode;
  onSelect: () => void;
};

type CommandPaletteProps = {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  commands: readonly CommandItem[];
  /** The typed text, for commands found on the server (tables and collections). */
  search: string;
  onSearchChange: (search: string) => void;
  /** Server results are on their way. */
  searching?: boolean;
};

/**
 * Jump anywhere and run actions from the keyboard. Presentational: the app decides which commands
 * exist and what they do.
 */
export function CommandPalette({
  open,
  onOpenChange,
  commands,
  search,
  onSearchChange,
  searching = false,
}: CommandPaletteProps) {
  const groups = useMemo(() => {
    const byGroup = new Map<string, CommandItem[]>();
    for (const command of commands) {
      byGroup.set(command.group, [...(byGroup.get(command.group) ?? []), command]);
    }
    return [...byGroup.entries()];
  }, [commands]);

  // Recent choices first, before anything is typed. Read when the palette opens.
  const recent = useMemo(() => {
    if (!open) return [];
    const byId = new Map(commands.map((command) => [command.id, command]));
    return recentCommandIds()
      .map((id) => byId.get(id))
      .filter((command): command is CommandItem => command !== undefined);
  }, [open, commands]);

  const run = (command: CommandItem) => {
    rememberCommand(command.id);
    onOpenChange(false);
    command.onSelect();
  };

  return (
    <Dialog
      open={open}
      onOpenChange={(next) => {
        onOpenChange(next);
        if (!next) onSearchChange("");
      }}
    >
      <DialogContent position="top" className="max-w-xl overflow-hidden p-0">
        <DialogTitle className="sr-only">Command palette</DialogTitle>
        <DialogDescription className="sr-only">
          Search pages, databases, tables and actions.
        </DialogDescription>
        <Command label="Command palette" loop filter={rank} className="flex flex-col">
          <div className="flex items-center gap-3 border-b px-4">
            <Search aria-hidden className="size-4 shrink-0 text-muted-foreground" />
            <Command.Input
              value={search}
              onValueChange={onSearchChange}
              placeholder="Search pages, databases, tables and actions…"
              className="h-13 flex-1 bg-transparent text-[15px] outline-none placeholder:text-muted-foreground"
            />
            {searching && <Spinner />}
            <Kbd>esc</Kbd>
          </div>
          <Command.List className="max-h-[min(60vh,26rem)] overflow-y-auto overscroll-contain p-2">
            <Command.Empty className="px-3 py-10 text-center text-sm text-muted-foreground">
              No results for “{search}”.
            </Command.Empty>
            {search === "" && recent.length > 0 && (
              <Group heading="Recent">
                {recent.map((command) => (
                  <Item
                    key={`recent-${command.id}`}
                    command={command}
                    value={`recent ${command.id}`}
                    onRun={run}
                    recent
                  />
                ))}
              </Group>
            )}
            {groups.map(([heading, items]) => (
              <Group key={heading} heading={heading}>
                {items.map((command) => (
                  <Item key={command.id} command={command} value={command.id} onRun={run} />
                ))}
              </Group>
            ))}
          </Command.List>
          <div className="flex items-center gap-4 border-t bg-muted/40 px-4 py-2 text-xs text-muted-foreground">
            <span className="flex items-center gap-1.5">
              <Kbd>↑</Kbd>
              <Kbd>↓</Kbd> to move
            </span>
            <span className="flex items-center gap-1.5">
              <Kbd>
                <CornerDownLeft aria-hidden className="size-3" />
              </Kbd>
              to open
            </span>
            <span className="ml-auto flex items-center gap-1.5">
              <Kbd>⌘</Kbd>
              <Kbd>K</Kbd> anywhere
            </span>
          </div>
        </Command>
      </DialogContent>
    </Dialog>
  );
}

/**
 * Ranks a command for the typed text: a word that starts with it beats a match inside a word, and
 * a command that only contains the letters in order (o…r…d) is not a match at all.
 */
export function rank(_value: string, search: string, keywords: string[] = []): number {
  const query = search.trim().toLowerCase();
  if (query === "") return 1;
  const [label = "", ...rest] = keywords.map((keyword) => keyword.toLowerCase());
  const words = (text: string) => text.split(/[^a-z0-9]+/);
  if (label.startsWith(query)) return 1;
  if (words(label).some((word) => word.startsWith(query))) return 0.9;
  if (label.includes(query)) return 0.7;
  if (rest.some((keyword) => keyword === query || words(keyword).some((word) => word.startsWith(query))))
    return 0.5;
  return 0;
}

function Group({ heading, children }: { heading: string; children: ReactNode }) {
  return (
    <Command.Group
      heading={heading}
      className="mb-1 [&_[cmdk-group-heading]]:px-2.5 [&_[cmdk-group-heading]]:pt-2 [&_[cmdk-group-heading]]:pb-1 [&_[cmdk-group-heading]]:text-[11px] [&_[cmdk-group-heading]]:font-semibold [&_[cmdk-group-heading]]:tracking-wider [&_[cmdk-group-heading]]:text-muted-foreground [&_[cmdk-group-heading]]:uppercase"
    >
      {children}
    </Command.Group>
  );
}

function Item({
  command,
  value,
  onRun,
  recent = false,
}: {
  command: CommandItem;
  value: string;
  onRun: (command: CommandItem) => void;
  recent?: boolean;
}) {
  const Icon = recent ? History : command.icon;
  return (
    <Command.Item
      value={value}
      keywords={[command.label, ...(command.keywords ?? [])]}
      onSelect={() => {
        onRun(command);
      }}
      className="flex h-10 cursor-pointer items-center gap-3 rounded-lg px-2.5 text-sm text-foreground data-[selected=true]:bg-primary-subtle data-[selected=true]:text-primary [&_svg]:size-4 [&_svg]:shrink-0"
    >
      <Icon aria-hidden className="text-muted-foreground in-data-[selected=true]:text-primary" />
      <span className="truncate">{command.label}</span>
      {command.hint && <span className="ml-auto shrink-0 text-xs text-muted-foreground">{command.hint}</span>}
    </Command.Item>
  );
}
