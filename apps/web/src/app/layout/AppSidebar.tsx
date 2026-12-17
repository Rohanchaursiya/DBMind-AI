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

export function AppSidebar() {
  return (
    <Sidebar>
      <SidebarHeader>
        <Database className="size-5 text-primary" aria-hidden />
        DBMind AI
      </SidebarHeader>
      <SidebarContent aria-label="Main">
        <NavigationSection title="Workspace" items={workspaceNavigation} />
        <NavigationSection title="Management" items={managementNavigation} />
      </SidebarContent>
      <SidebarFooter>
        <ApiVersion />
      </SidebarFooter>
    </Sidebar>
  );
}

function NavigationSection({ title, items }: { title: string; items: NavigationItem[] }) {
  return (
    <SidebarSection title={title}>
      {items.map(({ path, label, icon: Icon }) => (
        <SidebarItem key={path} asChild>
          <Link to={path} activeOptions={{ exact: true }}>
            <Icon aria-hidden />
            {label}
          </Link>
        </SidebarItem>
      ))}
    </SidebarSection>
  );
}
