import { Link, Outlet } from "@tanstack/react-router";
import { Database } from "lucide-react";

/** Centered single-column layout for sign-up, sign-in and email flows. */
export function AuthLayout() {
  return (
    <div className="flex min-h-full flex-col items-center justify-center gap-6 px-4 py-12">
      <Link to="/" className="flex items-center gap-2 text-lg font-semibold">
        <Database className="size-6 text-primary" aria-hidden />
        DBMind AI
      </Link>
      <main className="w-full max-w-md">
        <Outlet />
      </main>
    </div>
  );
}
