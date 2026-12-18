import type { LucideIcon } from "lucide-react";
import { cn } from "../lib/cn";

const TONES = {
  brand: "bg-brand-gradient text-white shadow-glow",
  primary: "bg-primary-subtle text-primary",
  neutral: "bg-muted text-muted-foreground",
  success: "bg-success/12 text-success",
  warning: "bg-warning/12 text-warning",
  danger: "bg-destructive/12 text-destructive",
  info: "bg-info/12 text-info",
} as const;

const SIZES = {
  sm: "size-7 rounded-lg [&_svg]:size-4",
  md: "size-10 rounded-xl [&_svg]:size-5",
  lg: "size-14 rounded-2xl [&_svg]:size-7",
} as const;

type IconTileProps = {
  icon: LucideIcon;
  tone?: keyof typeof TONES;
  size?: keyof typeof SIZES;
  className?: string;
};

/** A square tile holding an icon: the visual anchor of headers, empty states and features. */
export function IconTile({ icon: Icon, tone = "primary", size = "md", className }: IconTileProps) {
  return (
    <span
      className={cn("inline-flex shrink-0 items-center justify-center", TONES[tone], SIZES[size], className)}
    >
      <Icon aria-hidden />
    </span>
  );
}
