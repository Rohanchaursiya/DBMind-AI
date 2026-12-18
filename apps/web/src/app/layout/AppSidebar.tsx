import {
  Badge,
  Kbd,
  Logo,
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarHeader,
  SidebarItem,
  SidebarSection,
  Tooltip,
} from "@dbmind/ui";
import { Link } from "@tanstack/react-router";
import { PanelLeftClose, PanelLeftOpen } from "lucide-react";
import { ApiVersion } from "@/features/system";
import { toggleSidebar, useSidebarCollapsedPreference } from "@/shared/preferences/sidebar";
import { NAVIGATION_GROUPS, navigationItems } from "../navigation";
import { workspaceLayoutRoute } from "../routes/root";

export function AppSidebar() {
  const { workspaceId } = workspaceLayoutRoute.useParams();
  const collapsed = useSidebarCollapsedPreference();
  return (
    <Sidebar collapsed={collapsed}>
      <SidebarHeader>
        <Link to="/w/$workspaceId" params={{ workspaceId }} search={keepDatabase} aria-label="DBMind AI home">
          <Logo compact={collapsed} />
        </Link>
      </SidebarHeader>
      <SidebarContent aria-label="Main">
        {NAVIGATION_GROUPS.map((group) => {
          const items = navigationItems.filter((item) => item.group === group.id);
          const upcoming = items.every((item) => !item.available);
          return (
            <SidebarSection
              key={group.id}
              title={group.title}
              aside={
                upcoming ? <span className="font-medium tracking-normal normal-case">Soon</span> : undefined
              }
            >
              {items.map(({ to, label, shortLabel, icon: Icon, available }) => (
                <SidebarItem
                  key={to}
                  asChild
                  label={available ? label : `${label} (soon)`}
                  muted={!available}
                >
                  <Link
                    to={to}
                    params={{ workspaceId }}
                    // Only the selected database follows; other search state belongs to the page it was set on
                    search={keepDatabase}
                    activeOptions={{ exact: true, includeSearch: false }}
                  >
                    <Icon aria-hidden />
                    {!collapsed && (
                      <>
                        <span className="truncate">{shortLabel ?? label}</span>
                        {!available && !upcoming && (
                          <Badge className="ml-auto px-1.5 py-0 text-[10px]">Soon</Badge>
                        )}
                      </>
                    )}
                  </Link>
                </SidebarItem>
              ))}
            </SidebarSection>
          );
        })}
      </SidebarContent>
      <SidebarFooter>
        {!collapsed && <ApiVersion />}
        <Tooltip
          side="right"
          content={
            <>
              {collapsed ? "Expand sidebar" : "Collapse sidebar"} <Kbd className="bg-transparent">⌘B</Kbd>
            </>
          }
        >
          <button
            type="button"
            onClick={toggleSidebar}
            aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
            className="ml-auto inline-flex size-8 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-muted hover:text-foreground [&_svg]:size-4"
          >
            {collapsed ? <PanelLeftOpen aria-hidden /> : <PanelLeftClose aria-hidden />}
          </button>
        </Tooltip>
      </SidebarFooter>
    </Sidebar>
  );
}

const keepDatabase = (prev: { db?: string | undefined }) => (prev.db ? { db: prev.db } : {});
