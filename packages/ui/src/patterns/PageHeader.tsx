import type { LucideIcon } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "../lib/cn";
import { IconTile } from "../primitives/IconTile";

type PageHeaderProps = {
  title: string;
  description?: ReactNode;
  /** Buttons or other controls aligned to the right. */
  actions?: ReactNode;
  /** A small uppercase label above the title, e.g. the section or the engine. */
  eyebrow?: ReactNode;
  /** An icon tile before the title, for hero headers. */
  icon?: LucideIcon;
  /** Badges or facts under the description. */
  meta?: ReactNode;
  className?: string;
};

export function PageHeader({ title, description, actions, eyebrow, icon, meta, className }: PageHeaderProps) {
  return (
    <header className={cn("flex animate-enter flex-wrap items-start justify-between gap-4", className)}>
      <div className="flex min-w-0 items-start gap-4">
        {icon && <IconTile icon={icon} tone="brand" size="md" className="mt-0.5" />}
        <div className="grid min-w-0 gap-1">
          {eyebrow && (
            <p className="text-[11px] font-semibold tracking-wider text-primary uppercase">{eyebrow}</p>
          )}
          <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
          {description && <p className="text-muted-foreground">{description}</p>}
          {meta && <div className="mt-1.5 flex flex-wrap items-center gap-2">{meta}</div>}
        </div>
      </div>
      {actions && <div className="flex items-center gap-2">{actions}</div>}
    </header>
  );
}
