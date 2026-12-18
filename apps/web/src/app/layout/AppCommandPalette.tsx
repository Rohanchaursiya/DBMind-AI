import { toast } from "@dbmind/ui";
import { useNavigate } from "@tanstack/react-router";
import { Database, Link2, LogOut, Moon, PanelLeft, Plus, RefreshCw, Rows3, Sun, Table2 } from "lucide-react";
import { useMemo, useState } from "react";
import { useLogout } from "@/features/auth";
import {
  type CommandItem,
  CommandPalette,
  setCommandPaletteOpen,
  useCommandPaletteOpen,
} from "@/features/command-palette";
import { DATABASE_LABELS, useConnections } from "@/features/connections";
import { useStartDiscovery } from "@/features/discovery";
import { useSchemaEntities } from "@/features/schema-explorer";
import { useCanContribute, useCanManageWorkspace } from "@/features/workspaces";
import { useDebouncedValue } from "@/shared/hooks/useDebouncedValue";
import { toggleSidebar } from "@/shared/preferences/sidebar";
import { useTheme } from "@/shared/theme";
import { navigationItems } from "../navigation";
import { workspaceLayoutRoute } from "../routes/root";

/** The command palette's commands: what this app can do, wired to its routes. */
export function AppCommandPalette() {
  const { workspaceId } = workspaceLayoutRoute.useParams();
  const { db } = workspaceLayoutRoute.useSearch();
  const navigate = useNavigate();
  const open = useCommandPaletteOpen();
  const [search, setSearch] = useState("");
  const debounced = useDebouncedValue(search.trim(), 200);

  const connections = useConnections(workspaceId).data;
  const canManage = useCanManageWorkspace(workspaceId);
  const canContribute = useCanContribute(workspaceId);
  const { theme, toggleTheme } = useTheme();
  const logout = useLogout();
  const rediscover = useStartDiscovery(workspaceId, db ?? "");
  const entities = useSchemaEntities(
    { workspaceId, connectionId: db ?? "" },
    debounced,
    undefined,
    open && db !== undefined && debounced.length > 0,
  );

  const commands = useMemo(() => {
    const items: CommandItem[] = navigationItems.map((item) => ({
      id: `page:${item.to}`,
      label: item.label,
      group: "Pages",
      icon: item.icon,
      keywords: [item.description],
      hint: item.available ? undefined : "Soon",
      onSelect: () => void navigate({ to: item.to, params: { workspaceId }, search: db ? { db } : {} }),
    }));

    for (const connection of connections ?? []) {
      items.push({
        id: `db:${connection.id}`,
        label: connection.name,
        group: "Databases",
        icon: Database,
        keywords: [DATABASE_LABELS[connection.type], connection.environment, "switch database"],
        hint: connection.id === db ? "Selected" : DATABASE_LABELS[connection.type],
        onSelect: () => void navigate({ to: ".", search: { db: connection.id } }),
      });
    }

    for (const entity of entities.data?.pages.flatMap((page) => page.items) ?? []) {
      items.push({
        id: `entity:${entity.id}`,
        label: entity.name,
        group: "Tables & collections",
        icon: entity.kind === "COLLECTION" ? Rows3 : Table2,
        // Already matched by the server: the typed text must not filter it out again.
        keywords: [debounced, entity.schema],
        hint: entity.schema,
        onSelect: () =>
          void navigate({
            to: "/w/$workspaceId/schema",
            params: { workspaceId },
            search: { db: db ?? "", entity: entity.id },
          }),
      });
    }

    if (canManage) {
      items.push({
        id: "action:add-connection",
        label: "Add a connection",
        group: "Actions",
        icon: Plus,
        keywords: ["new database", "connect"],
        onSelect: () =>
          void navigate({
            to: "/w/$workspaceId/connections/new",
            params: { workspaceId },
            search: db ? { db } : {},
          }),
      });
    }
    if (canContribute && db) {
      items.push({
        id: "action:rediscover",
        label: "Rediscover the selected database",
        group: "Actions",
        icon: RefreshCw,
        keywords: ["refresh schema", "discovery"],
        onSelect: () => {
          rediscover.mutate(undefined, {
            onSuccess: () => toast.success("Discovery started"),
          });
        },
      });
    }
    items.push(
      {
        id: "action:theme",
        label: theme === "dark" ? "Switch to light theme" : "Switch to dark theme",
        group: "Actions",
        icon: theme === "dark" ? Sun : Moon,
        keywords: ["theme", "dark", "light", "appearance"],
        onSelect: toggleTheme,
      },
      {
        id: "action:sidebar",
        label: "Collapse or expand the sidebar",
        group: "Actions",
        icon: PanelLeft,
        keywords: ["sidebar", "navigation"],
        hint: "⌘B",
        onSelect: toggleSidebar,
      },
      {
        id: "action:copy-link",
        label: "Copy a link to this page",
        group: "Actions",
        icon: Link2,
        keywords: ["share", "url"],
        onSelect: () => {
          void navigator.clipboard.writeText(window.location.href).then(() => toast.success("Link copied"));
        },
      },
      {
        id: "action:sign-out",
        label: "Sign out",
        group: "Actions",
        icon: LogOut,
        keywords: ["log out"],
        onSelect: () => {
          void logout
            .mutateAsync()
            .catch(() => undefined)
            .finally(() => void navigate({ to: "/login" }));
        },
      },
    );
    return items;
  }, [
    connections,
    entities.data,
    debounced,
    db,
    workspaceId,
    canManage,
    canContribute,
    theme,
    toggleTheme,
    navigate,
    rediscover,
    logout,
  ]);

  return (
    <CommandPalette
      open={open}
      onOpenChange={setCommandPaletteOpen}
      commands={commands}
      search={search}
      onSearchChange={setSearch}
      searching={entities.isFetching}
    />
  );
}
