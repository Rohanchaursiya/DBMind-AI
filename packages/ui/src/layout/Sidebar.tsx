import { Slot } from "radix-ui";
import type { ComponentProps } from "react";
import { cn } from "../lib/cn";

/** Application sidebar, composed from parts. Navigation links are supplied by the app (router-agnostic). */
export function Sidebar({ className, ...props }: ComponentProps<"aside">) {
  return <aside className={cn("flex w-64 shrink-0 flex-col border-r bg-surface", className)} {...props} />;
}

export function SidebarHeader({ className, ...props }: ComponentProps<"div">) {
  return (
    <div className={cn("flex h-14 items-center gap-2 border-b px-4 font-semibold", className)} {...props} />
  );
}

export function SidebarContent({ className, ...props }: ComponentProps<"nav">) {
  return <nav className={cn("flex-1 overflow-y-auto p-3", className)} {...props} />;
}

export function SidebarFooter({ className, ...props }: ComponentProps<"div">) {
  return <div className={cn("border-t px-4 py-3 text-xs text-muted-foreground", className)} {...props} />;
}

type SidebarSectionProps = ComponentProps<"div"> & { title: string };

export function SidebarSection({ title, className, children, ...props }: SidebarSectionProps) {
  return (
    <div className={cn("mb-4", className)} {...props}>
      <p className="px-2 pb-1 text-xs font-medium tracking-wide text-muted-foreground uppercase">{title}</p>
      <ul className="space-y-0.5">{children}</ul>
    </div>
  );
}

type SidebarItemProps = ComponentProps<"a"> & {
  /** Render the child (e.g. a router Link) as the item. */
  asChild?: boolean;
};

/**
 * One navigation entry. Active styling applies when the link has `aria-current="page"` or
 * `data-status="active"` (set by TanStack Router's Link).
 */
export function SidebarItem({ asChild = false, className, ...props }: SidebarItemProps) {
  const Component = asChild ? Slot.Root : "a";
  return (
    <li>
      <Component
        className={cn(
          "flex items-center gap-2.5 rounded-md px-2 py-1.5 text-sm text-muted-foreground transition-colors hover:bg-muted hover:text-foreground [&_svg]:size-4",
          "aria-[current=page]:bg-primary-subtle aria-[current=page]:font-medium aria-[current=page]:text-primary",
          "data-[status=active]:bg-primary-subtle data-[status=active]:font-medium data-[status=active]:text-primary",
          className,
        )}
        {...props}
      />
    </li>
  );
}
