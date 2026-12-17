import {
  Activity,
  Bell,
  BookOpen,
  Cable,
  Gauge,
  LayoutDashboard,
  type LucideIcon,
  MessageSquareText,
  Network,
  Settings,
  ShieldAlert,
  Users,
  UsersRound,
} from "lucide-react";

/** Every page in the sidebar. Each must exist as a route (the compiler checks the links). */
export type ModuleRoutePath =
  | "/w/$workspaceId"
  | "/w/$workspaceId/schema"
  | "/w/$workspaceId/usage"
  | "/w/$workspaceId/users"
  | "/w/$workspaceId/assistant"
  | "/w/$workspaceId/performance"
  | "/w/$workspaceId/health"
  | "/w/$workspaceId/docs"
  | "/w/$workspaceId/connections"
  | "/w/$workspaceId/alerts"
  | "/w/$workspaceId/team"
  | "/w/$workspaceId/settings";

export type NavigationItem = {
  to: ModuleRoutePath;
  label: string;
  icon: LucideIcon;
  description: string;
  /** PRD delivery phase (see docs/adr/0001-tech-stack.md). */
  phase: 1 | 2 | 3 | 4;
};

/** Sidebar order and wording follow PRD section 4.1. */
export const workspaceNavigation: NavigationItem[] = [
  {
    to: "/w/$workspaceId",
    label: "Overview",
    icon: LayoutDashboard,
    phase: 1,
    description: "A consolidated overview of the selected database.",
  },
  {
    to: "/w/$workspaceId/schema",
    label: "Schema Explorer",
    icon: Network,
    phase: 1,
    description: "Discover and visualize tables, collections, fields and relationships.",
  },
  {
    to: "/w/$workspaceId/usage",
    label: "Usage Intelligence",
    icon: Activity,
    phase: 2,
    description: "How the database is used: queries, hot entities and trends.",
  },
  {
    to: "/w/$workspaceId/users",
    label: "User Analytics",
    icon: Users,
    phase: 4,
    description: "Application-level user activity. Requires app instrumentation.",
  },
  {
    to: "/w/$workspaceId/assistant",
    label: "AI Query Assistant",
    icon: MessageSquareText,
    phase: 3,
    description: "Ask questions in natural language; get validated, read-only queries.",
  },
  {
    to: "/w/$workspaceId/performance",
    label: "Performance & Cost",
    icon: Gauge,
    phase: 2,
    description: "Latency, slow queries, index usage and resource consumption.",
  },
  {
    to: "/w/$workspaceId/health",
    label: "Health & Anomalies",
    icon: ShieldAlert,
    phase: 3,
    description: "Database health and unusual activity, based on collected telemetry.",
  },
  {
    to: "/w/$workspaceId/docs",
    label: "Documentation",
    icon: BookOpen,
    phase: 3,
    description: "Generated, versioned documentation and a searchable data dictionary.",
  },
];

export const managementNavigation: NavigationItem[] = [
  {
    to: "/w/$workspaceId/connections",
    label: "Database Connections",
    icon: Cable,
    phase: 1,
    description: "Add, test and manage read-only database connections.",
  },
  {
    to: "/w/$workspaceId/alerts",
    label: "Alerts & Notifications",
    icon: Bell,
    phase: 3,
    description: "Thresholds, alert history and notification channels.",
  },
  {
    to: "/w/$workspaceId/team",
    label: "Team & Access",
    icon: UsersRound,
    phase: 4,
    description: "Members, roles and access control.",
  },
  {
    to: "/w/$workspaceId/settings",
    label: "Settings",
    icon: Settings,
    phase: 1,
    description: "Workspace settings.",
  },
];

export const navigationItems = [...workspaceNavigation, ...managementNavigation];

export function navigationItem(to: ModuleRoutePath): NavigationItem {
  const item = navigationItems.find((candidate) => candidate.to === to);
  if (!item) {
    throw new Error(`No navigation item for ${to}`);
  }
  return item;
}
