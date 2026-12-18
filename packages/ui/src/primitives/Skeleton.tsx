import type { ComponentProps } from "react";
import { cn } from "../lib/cn";

/** Placeholder shown while content loads; give it the size of the content it stands in for. */
export function Skeleton({ className, ...props }: ComponentProps<"div">) {
  return (
    <div
      aria-hidden
      className={cn(
        "animate-shimmer rounded-lg bg-muted bg-[linear-gradient(90deg,transparent,color-mix(in_oklch,var(--surface)_55%,transparent),transparent)] bg-size-[200%_100%]",
        className,
      )}
      {...props}
    />
  );
}
