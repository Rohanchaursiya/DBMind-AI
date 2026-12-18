import { cn } from "@dbmind/ui";
import type { DatabaseType } from "../api/connections";

const MARKS: Record<DatabaseType, { letters: string; tone: string }> = {
  POSTGRESQL: { letters: "PG", tone: "bg-info/12 text-info ring-info/25" },
  MONGODB: { letters: "MG", tone: "bg-success/12 text-success ring-success/25" },
};

/** A monogram for the database engine (generic, not the vendors' logos). */
export function EngineMark({ type, className }: { type: DatabaseType; className?: string }) {
  const { letters, tone } = MARKS[type];
  return (
    <span
      aria-hidden
      className={cn(
        "inline-flex size-9 shrink-0 items-center justify-center rounded-lg font-mono text-xs font-bold ring-1 ring-inset",
        tone,
        className,
      )}
    >
      {letters}
    </span>
  );
}
