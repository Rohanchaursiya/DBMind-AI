import { Tooltip as Primitive } from "radix-ui";
import type { ReactNode } from "react";
import { cn } from "../lib/cn";

/** Mount once near the root so tooltips share one open delay. */
export const TooltipProvider = Primitive.Provider;

type TooltipProps = {
  content: ReactNode;
  children: ReactNode;
  side?: "top" | "right" | "bottom" | "left";
  /** Render nothing extra when false, e.g. to show a label only in a collapsed sidebar. */
  enabled?: boolean;
  className?: string;
};

/**
 * A short label shown on hover and keyboard focus. Not for essential information: the trigger
 * must have its own accessible name.
 */
export function Tooltip({ content, children, side = "top", enabled = true, className }: TooltipProps) {
  if (!enabled) return children;
  return (
    <Primitive.Root delayDuration={300}>
      <Primitive.Trigger asChild>{children}</Primitive.Trigger>
      <Primitive.Portal>
        <Primitive.Content
          side={side}
          sideOffset={8}
          className={cn(
            "z-50 flex animate-pop items-center gap-2 rounded-lg bg-foreground px-2.5 py-1.5 text-xs font-medium text-background shadow-lg",
            className,
          )}
        >
          {content}
        </Primitive.Content>
      </Primitive.Portal>
    </Primitive.Root>
  );
}
