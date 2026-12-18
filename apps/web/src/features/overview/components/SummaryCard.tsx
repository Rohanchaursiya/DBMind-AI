import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle, IconTile } from "@dbmind/ui";
import type { LucideIcon } from "lucide-react";
import type { ReactNode } from "react";

type SummaryCardProps = {
  title: string;
  icon?: LucideIcon;
  description?: ReactNode;
  children: ReactNode;
  /** Usually a link to the page with the details. */
  action?: ReactNode;
};

/** Presentational: a titled card of facts with an optional link to more. */
export function SummaryCard({ title, icon, description, children, action }: SummaryCardProps) {
  return (
    <Card aria-label={title} className="flex flex-col transition-shadow duration-200 hover:shadow-md">
      <CardHeader className="flex-row items-start gap-3">
        {icon && <IconTile icon={icon} size="sm" />}
        <div className="grid gap-0.5">
          <CardTitle>{title}</CardTitle>
          {description && <CardDescription>{description}</CardDescription>}
        </div>
      </CardHeader>
      <CardContent className="grid flex-1 content-start gap-2 text-sm">{children}</CardContent>
      {action && <CardFooter>{action}</CardFooter>}
    </Card>
  );
}

/** One "label: value" line inside a summary card. */
export function Fact({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex items-baseline justify-between gap-3">
      <dt className="text-muted-foreground">{label}</dt>
      <dd className="text-right font-medium">{children}</dd>
    </div>
  );
}
