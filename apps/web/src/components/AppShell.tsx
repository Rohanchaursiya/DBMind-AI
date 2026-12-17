import { Link, Outlet } from "@tanstack/react-router";
import { Database } from "lucide-react";
import { managementModules, type NavModule, workspaceModules } from "../app/modules";

export function AppShell() {
  return (
    <div className="flex h-full bg-zinc-50 text-zinc-900">
      <aside className="flex w-64 shrink-0 flex-col border-r border-zinc-200 bg-white">
        <div className="flex h-14 items-center gap-2 border-b border-zinc-200 px-4 font-semibold">
          <Database className="size-5 text-indigo-600" aria-hidden />
          DBMind AI
        </div>
        <nav className="flex-1 overflow-y-auto p-3">
          <NavSection title="Workspace" modules={workspaceModules} />
          <NavSection title="Management" modules={managementModules} />
        </nav>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-14 items-center gap-3 border-b border-zinc-200 bg-white px-6">
          {/* Workspace, database and date-range selectors land with Phase 1 connections. */}
          <span className="rounded-md border border-dashed border-zinc-300 px-3 py-1.5 text-sm text-zinc-500">
            No database connected
          </span>
        </header>
        <main className="flex-1 overflow-y-auto p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

function NavSection({ title, modules }: { title: string; modules: NavModule[] }) {
  return (
    <div className="mb-4">
      <p className="px-2 pb-1 text-xs font-medium uppercase tracking-wide text-zinc-400">{title}</p>
      <ul className="space-y-0.5">
        {modules.map(({ path, label, icon: Icon }) => (
          <li key={path}>
            <Link
              to={path}
              activeOptions={{ exact: true }}
              className="flex items-center gap-2.5 rounded-md px-2 py-1.5 text-sm text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900"
              activeProps={{ className: "bg-indigo-50 font-medium text-indigo-700 hover:bg-indigo-50" }}
            >
              <Icon className="size-4" aria-hidden />
              {label}
            </Link>
          </li>
        ))}
      </ul>
    </div>
  );
}
