import type { LucideIcon } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "../lib/cn";
import { IconTile } from "../primitives/IconTile";

type EmptyStateProps = {
  title: string;
  description?: ReactNode;
  icon?: LucideIcon;
  /** Usually the button that creates the first item. */
  action?: ReactNode;
  className?: string;
};

export function EmptyState({ title, description, icon: Icon, action, className }: EmptyStateProps) {
  return (
    <div
      className={cn(
        "flex animate-enter flex-col items-center gap-4 rounded-2xl border border-dashed bg-surface/50 px-6 py-14 text-center",
        className,
      )}
    >
      {Icon && <IconTile icon={Icon} tone="primary" size="lg" />}
      <div className="grid gap-1.5">
        <h2 className="text-base font-semibold tracking-tight">{title}</h2>
        {description && <p className="max-w-md text-sm text-muted-foreground">{description}</p>}
      </div>
      {action}
    </div>
  );
}
