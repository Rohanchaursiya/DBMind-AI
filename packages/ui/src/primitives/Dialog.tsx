import { Dialog as Primitive } from "radix-ui";
import type { ComponentProps, ReactNode } from "react";
import { cn } from "../lib/cn";

/** Accessible modal (focus trap, Escape, scroll lock) from Radix. Dialog > DialogContent. */
export const Dialog = Primitive.Root;
export const DialogTrigger = Primitive.Trigger;
export const DialogTitle = Primitive.Title;
export const DialogDescription = Primitive.Description;

type DialogContentProps = ComponentProps<typeof Primitive.Content> & {
  children: ReactNode;
  /** Pinned near the top (command palettes), instead of centred. */
  position?: "center" | "top";
};

export function DialogContent({ className, children, position = "center", ...props }: DialogContentProps) {
  return (
    <Primitive.Portal>
      <Primitive.Overlay className="fixed inset-0 z-50 animate-[enter_0.15s_ease-out] bg-black/40 backdrop-blur-[2px] dark:bg-black/70" />
      <Primitive.Content
        className={cn(
          "fixed left-1/2 z-50 w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 animate-pop rounded-2xl border bg-surface-raised shadow-lg outline-none",
          position === "center" ? "top-1/2 -translate-y-1/2" : "top-[12vh]",
          className,
        )}
        {...props}
      >
        {children}
      </Primitive.Content>
    </Primitive.Portal>
  );
}
