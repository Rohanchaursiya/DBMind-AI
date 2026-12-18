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

/** How a "Soon" preview page illustrates the module. */
export type PreviewStyle = "chart" | "table" | "chat" | "timeline";

export type NavigationGroup = "workspace" | "insights" | "manage";

export type NavigationItem = {
  to: ModuleRoutePath;
  label: string;
  /** A shorter label for the sidebar, when the full one does not fit next to a tag. */
  shortLabel?: string;
  icon: LucideIcon;
  description: string;
  /** PRD delivery phase (see docs/adr/0001-tech-stack.md). */
  phase: 1 | 2 | 3 | 4;
  group: NavigationGroup;
  /** Built and usable today; otherwise the page previews what is coming. */
  available: boolean;
  /** What the module will do, shown on its preview page. */
  highlights: readonly [string, string, string];
  preview: PreviewStyle;
};

export const NAVIGATION_GROUPS: readonly { id: NavigationGroup; title: string }[] = [
  { id: "workspace", title: "Workspace" },
  { id: "insights", title: "Insights" },
  { id: "manage", title: "Manage" },
];

/** Sidebar order: what works today first, then upcoming modules in PRD order (section 4.1). */
export const navigationItems: NavigationItem[] = [
  {
    to: "/w/$workspaceId",
    label: "Overview",
    icon: LayoutDashboard,
    phase: 1,
    group: "workspace",
    available: true,
    description: "A consolidated overview of the selected database.",
    highlights: ["Size, rows and activity", "Recent schema changes", "Connection health"],
    preview: "chart",
  },
  {
    to: "/w/$workspaceId/schema",
    label: "Schema Explorer",
    icon: Network,
    phase: 1,
    group: "workspace",
    available: true,
    description: "Discover and visualize tables, collections, fields and relationships.",
    highlights: ["Interactive ER diagram", "Inferred relationships", "Change history"],
    preview: "table",
  },
  {
    to: "/w/$workspaceId/usage",
    label: "Usage Intelligence",
    icon: Activity,
    phase: 2,
    group: "insights",
    available: false,
    description: "How the database is used: queries, hot entities and trends.",
    highlights: [
      "Top queries by calls and time",
      "The busiest tables and collections",
      "Read/write mix and trends over 30 days",
    ],
    preview: "chart",
  },
  {
    to: "/w/$workspaceId/performance",
    label: "Performance & Cost",
    icon: Gauge,
    phase: 2,
    group: "insights",
    available: false,
    description: "Latency, slow queries, index usage and resource consumption.",
    highlights: [
      "Slow queries with execution plans",
      "Unused and missing indexes",
      "Storage growth and a monthly cost estimate",
    ],
    preview: "table",
  },
  {
    to: "/w/$workspaceId/health",
    label: "Health & Anomalies",
    icon: ShieldAlert,
    phase: 3,
    group: "insights",
    available: false,
    description: "Database health and unusual activity, based on collected telemetry.",
    highlights: [
      "A health score per database",
      "Anomalies against the usual baseline",
      "What changed when it happened",
    ],
    preview: "timeline",
  },
  {
    to: "/w/$workspaceId/assistant",
    label: "AI Query Assistant",
    icon: MessageSquareText,
    phase: 3,
    group: "insights",
    available: false,
    description: "Ask questions in natural language; get validated, read-only queries.",
    highlights: ["Ask in plain language", "Queries checked to be read-only", "Explained step by step"],
    preview: "chat",
  },
  {
    to: "/w/$workspaceId/docs",
    label: "Documentation",
    icon: BookOpen,
    phase: 3,
    group: "insights",
    available: false,
    description: "Generated, versioned documentation and a searchable data dictionary.",
    highlights: ["Generated from the schema", "Versioned with every change", "A searchable data dictionary"],
    preview: "table",
  },
  {
    to: "/w/$workspaceId/users",
    label: "User Analytics",
    icon: Users,
    phase: 4,
    group: "insights",
    available: false,
    description: "Application-level user activity. Requires app instrumentation.",
    highlights: ["Active users and retention", "Feature usage", "Funnels from your own events"],
    preview: "chart",
  },
  {
    to: "/w/$workspaceId/connections",
    label: "Database Connections",
    icon: Cable,
    phase: 1,
    group: "manage",
    available: true,
    description: "Add, test and manage read-only database connections.",
    highlights: ["PostgreSQL and MongoDB", "Encrypted credentials", "Read-only by design"],
    preview: "table",
  },
  {
    to: "/w/$workspaceId/alerts",
    label: "Alerts & Notifications",
    shortLabel: "Alerts",
    icon: Bell,
    phase: 3,
    group: "manage",
    available: false,
    description: "Thresholds, alert history and notification channels.",
    highlights: ["Thresholds on any metric", "Email, Slack and webhooks", "A history of every alert"],
    preview: "timeline",
  },
  {
    to: "/w/$workspaceId/team",
    label: "Team & Access",
    icon: UsersRound,
    phase: 4,
    group: "manage",
    available: false,
    description: "Members, roles and access control.",
    highlights: ["Invite your team", "Roles from owner to viewer", "Single sign-on"],
    preview: "table",
  },
  {
    to: "/w/$workspaceId/settings",
    label: "Settings",
    icon: Settings,
    phase: 1,
    group: "manage",
    available: true,
    description: "Workspace settings.",
    highlights: ["Rename the workspace", "Delete the workspace", "More to come"],
    preview: "table",
  },
];

export function navigationItem(to: ModuleRoutePath): NavigationItem {
  const item = navigationItems.find((candidate) => candidate.to === to);
  if (!item) {
    throw new Error(`No navigation item for ${to}`);
  }
  return item;
}
