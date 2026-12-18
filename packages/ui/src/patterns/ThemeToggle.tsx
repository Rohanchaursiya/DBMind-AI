import { Moon, Sun } from "lucide-react";
import { Button } from "../primitives/Button";
import { cn } from "../lib/cn";

type ThemeToggleProps = {
  theme: "light" | "dark";
  onToggle: () => void;
  className?: string;
};

/**
 * Round button that switches between light and dark. It shows where a click takes you: a sun in
 * dark mode, a moon in light mode, and its label says the same.
 */
export function ThemeToggle({ theme, onToggle, className }: ThemeToggleProps) {
  const dark = theme === "dark";
  return (
    <Button
      type="button"
      variant="outline"
      size="icon"
      aria-label={dark ? "Switch to light theme" : "Switch to dark theme"}
      title={dark ? "Switch to light theme" : "Switch to dark theme"}
      onClick={onToggle}
      className={cn("rounded-full", className)}
    >
      {dark ? <Sun aria-hidden className="text-warning" /> : <Moon aria-hidden className="text-foreground" />}
    </Button>
  );
}
