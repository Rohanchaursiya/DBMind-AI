import type { LucideIcon } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "../lib/cn";

type StatCardProps = {
  label: string;
  icon?: LucideIcon;
  /** Omitted when there is no value: the card then shows "Not available" and the hint as the reason. */
  value?: ReactNode;
  /** Context under the value, or the reason there is none. */
  hint?: ReactNode;
  /** What to say instead of a value. */
  missingLabel?: string;
  className?: string;
};

/**
 * One figure at a glance. A missing figure is shown as missing, never as zero.
 * It is a labelled group, so assistive technology reads the label with the value.
 */
export function StatCard({
  label,
  icon: Icon,
  value,
  hint,
  missingLabel = "Not available",
  className,
}: StatCardProps) {
  const missing = value === undefined || value === null;
  return (
    <section
      aria-label={label}
      className={cn("grid content-start gap-1.5 rounded-lg border bg-surface p-4 shadow-xs", className)}
    >
      <p className="flex items-center gap-1.5 text-sm text-muted-foreground">
        {Icon && <Icon aria-hidden className="size-4" />}
        {label}
      </p>
      <p
        className={cn(
          "text-2xl font-semibold tabular-nums",
          missing && "text-base font-medium text-muted-foreground",
        )}
      >
        {missing ? missingLabel : value}
      </p>
      {hint && <p className="text-xs text-muted-foreground">{hint}</p>}
    </section>
  );
}
