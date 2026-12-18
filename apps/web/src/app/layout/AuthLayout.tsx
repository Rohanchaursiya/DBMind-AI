import { ThemeToggle } from "@dbmind/ui";
import { Link, Outlet } from "@tanstack/react-router";
import { Database } from "lucide-react";
import { useTheme } from "@/shared/theme";

/** Centered single-column layout for sign-up, sign-in and email flows. */
export function AuthLayout() {
  const { theme, toggleTheme } = useTheme();
  return (
    <div className="relative flex min-h-full flex-col items-center justify-center gap-6 px-4 py-12">
      <ThemeToggle theme={theme} onToggle={toggleTheme} className="absolute top-4 right-4" />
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
