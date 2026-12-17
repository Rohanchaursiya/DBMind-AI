import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarHeader,
  SidebarItem,
  SidebarSection,
} from "@dbmind/ui";
import { Link } from "@tanstack/react-router";
import { Database } from "lucide-react";
import { ApiVersion } from "@/features/system";
import { managementNavigation, type NavigationItem, workspaceNavigation } from "../navigation";
import { workspaceLayoutRoute } from "../routes/root";

export function AppSidebar() {
  const { workspaceId } = workspaceLayoutRoute.useParams();
  return (
    <Sidebar>
      <SidebarHeader>
        <Database className="size-5 text-primary" aria-hidden />
        DBMind AI
      </SidebarHeader>
      <SidebarContent aria-label="Main">
        <NavigationSection title="Workspace" items={workspaceNavigation} workspaceId={workspaceId} />
        <NavigationSection title="Management" items={managementNavigation} workspaceId={workspaceId} />
      </SidebarContent>
      <SidebarFooter>
        <ApiVersion />
      </SidebarFooter>
    </Sidebar>
  );
}

type NavigationSectionProps = { title: string; items: NavigationItem[]; workspaceId: string };

function NavigationSection({ title, items, workspaceId }: NavigationSectionProps) {
  return (
    <SidebarSection title={title}>
      {items.map(({ to, label, icon: Icon }) => (
        <SidebarItem key={to} asChild>
          <Link
            to={to}
            params={{ workspaceId }}
            search={true}
            activeOptions={{ exact: true, includeSearch: false }}
          >
            <Icon aria-hidden />
            {label}
          </Link>
        </SidebarItem>
      ))}
    </SidebarSection>
  );
}
