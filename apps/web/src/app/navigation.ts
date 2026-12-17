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

export type NavigationItem = {
  path: string;
  label: string;
  icon: LucideIcon;
  description: string;
  /** PRD delivery phase (see docs/adr/0001-tech-stack.md). */
  phase: 1 | 2 | 3 | 4;
};

/** Sidebar order and wording follow PRD section 4.1. */
export const workspaceNavigation: NavigationItem[] = [
  {
    path: "/",
    label: "Overview",
    icon: LayoutDashboard,
    phase: 1,
    description: "A consolidated overview of the selected database.",
  },
  {
    path: "/schema",
    label: "Schema Explorer",
    icon: Network,
    phase: 1,
    description: "Discover and visualize tables, collections, fields and relationships.",
  },
  {
    path: "/usage",
    label: "Usage Intelligence",
    icon: Activity,
    phase: 2,
    description: "How the database is used: queries, hot entities and trends.",
  },
  {
    path: "/users",
    label: "User Analytics",
    icon: Users,
    phase: 4,
    description: "Application-level user activity. Requires app instrumentation.",
  },
  {
    path: "/assistant",
    label: "AI Query Assistant",
    icon: MessageSquareText,
    phase: 3,
    description: "Ask questions in natural language; get validated, read-only queries.",
  },
  {
    path: "/performance",
    label: "Performance & Cost",
    icon: Gauge,
    phase: 2,
    description: "Latency, slow queries, index usage and resource consumption.",
  },
  {
    path: "/health",
    label: "Health & Anomalies",
    icon: ShieldAlert,
    phase: 3,
    description: "Database health and unusual activity, based on collected telemetry.",
  },
  {
    path: "/docs",
    label: "Documentation",
    icon: BookOpen,
    phase: 3,
    description: "Generated, versioned documentation and a searchable data dictionary.",
  },
];

export const managementNavigation: NavigationItem[] = [
  {
    path: "/connections",
    label: "Database Connections",
    icon: Cable,
    phase: 1,
    description: "Add, test and manage read-only database connections.",
  },
  {
    path: "/alerts",
    label: "Alerts & Notifications",
    icon: Bell,
    phase: 3,
    description: "Thresholds, alert history and notification channels.",
  },
  {
    path: "/team",
    label: "Team & Access",
    icon: UsersRound,
    phase: 4,
    description: "Members, roles and access control.",
  },
  { path: "/settings", label: "Settings", icon: Settings, phase: 1, description: "Workspace settings." },
];

export const navigationItems = [...workspaceNavigation, ...managementNavigation];
