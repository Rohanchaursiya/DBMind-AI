import { cva, type VariantProps } from "class-variance-authority";
import { CircleAlert, CircleCheck, Info, TriangleAlert } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "../lib/cn";

const alertVariants = cva(
  "flex gap-3 rounded-md border p-3 text-sm [&_svg]:mt-0.5 [&_svg]:size-4 [&_svg]:shrink-0",
  {
    variants: {
      tone: {
        info: "border-info/30 bg-info/5 [&_svg]:text-info",
        success: "border-success/30 bg-success/5 [&_svg]:text-success",
        warning: "border-warning/30 bg-warning/5 [&_svg]:text-warning",
        danger: "border-destructive/30 bg-destructive/5 [&_svg]:text-destructive",
      },
    },
    defaultVariants: { tone: "info" },
  },
);

const ICONS = { info: Info, success: CircleCheck, warning: TriangleAlert, danger: CircleAlert } as const;

type AlertProps = VariantProps<typeof alertVariants> & {
  title?: string;
  children?: ReactNode;
  className?: string;
};

/** Inline message. Danger alerts are announced immediately; others politely. */
export function Alert({ tone = "info", title, children, className }: AlertProps) {
  const resolvedTone = tone ?? "info";
  const Icon = ICONS[resolvedTone];
  return (
    <div
      role={resolvedTone === "danger" ? "alert" : "status"}
      className={cn(alertVariants({ tone }), className)}
    >
      <Icon aria-hidden />
      <div className="grid gap-1">
        {title && <p className="font-medium">{title}</p>}
        {children && <div className="text-muted-foreground">{children}</div>}
      </div>
    </div>
  );
}
