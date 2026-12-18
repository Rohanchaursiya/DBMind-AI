import { Slot } from "radix-ui";
import { type ComponentProps, createContext, type ReactNode, useContext } from "react";
import { cn } from "../lib/cn";
import { Tooltip } from "../primitives/Tooltip";

const CollapsedContext = createContext(false);

/** Whether the surrounding sidebar is collapsed to an icon rail. */
export function useSidebarCollapsed() {
  return useContext(CollapsedContext);
}

type SidebarProps = ComponentProps<"aside"> & {
  /** An icon rail: labels become tooltips. */
  collapsed?: boolean;
};

/** Application sidebar, composed from parts. Navigation links are supplied by the app (router-agnostic). */
export function Sidebar({ collapsed = false, className, ...props }: SidebarProps) {
  return (
    <CollapsedContext.Provider value={collapsed}>
      <aside
        data-collapsed={collapsed || undefined}
        className={cn(
          "flex shrink-0 flex-col border-r bg-sidebar transition-[width] duration-200 ease-out",
          collapsed ? "w-16" : "w-64",
          className,
        )}
        {...props}
      />
    </CollapsedContext.Provider>
  );
}

export function SidebarHeader({ className, ...props }: ComponentProps<"div">) {
  const collapsed = useSidebarCollapsed();
  return (
    <div
      className={cn("flex h-14 items-center gap-2 px-4", collapsed && "justify-center px-0", className)}
      {...props}
    />
  );
}

export function SidebarContent({ className, ...props }: ComponentProps<"nav">) {
  const collapsed = useSidebarCollapsed();
  return (
    <nav className={cn("flex-1 overflow-y-auto px-3 py-2", collapsed && "px-2", className)} {...props} />
  );
}

export function SidebarFooter({ className, ...props }: ComponentProps<"div">) {
  const collapsed = useSidebarCollapsed();
  return (
    <div
      className={cn(
        "flex items-center gap-2 border-t px-3 py-2.5 text-xs text-muted-foreground",
        collapsed && "flex-col px-2",
        className,
      )}
      {...props}
    />
  );
}

type SidebarSectionProps = ComponentProps<"div"> & { title: string; aside?: ReactNode };

export function SidebarSection({ title, aside, className, children, ...props }: SidebarSectionProps) {
  const collapsed = useSidebarCollapsed();
  return (
    <div className={cn("mb-5", className)} {...props}>
      {collapsed ? (
        <hr className="mx-2 mb-2 border-border" aria-hidden />
      ) : (
        <p className="flex items-center justify-between px-2.5 pb-1.5 text-[11px] font-semibold tracking-wider text-muted-foreground/80 uppercase">
          {title}
          {aside}
        </p>
      )}
      <ul className="space-y-0.5" aria-label={collapsed ? title : undefined}>
        {children}
      </ul>
    </div>
  );
}

type SidebarItemProps = ComponentProps<"a"> & {
  /** Render the child (e.g. a router Link) as the item. */
  asChild?: boolean;
  /** Shown as a tooltip, and used as the accessible name, when the sidebar is collapsed. */
  label: string;
  /** De-emphasised (upcoming modules). */
  muted?: boolean;
};

/**
 * One navigation entry. Active styling applies when the link has `aria-current="page"` or
 * `data-status="active"` (set by TanStack Router's Link): a tinted background and a gradient
 * indicator on the left.
 */
export function SidebarItem({
  asChild = false,
  label,
  muted = false,
  className,
  children,
  ...props
}: SidebarItemProps) {
  const collapsed = useSidebarCollapsed();
  const Component = asChild ? Slot.Root : "a";
  return (
    <li>
      <Tooltip content={label} side="right" enabled={collapsed}>
        <Component
          aria-label={collapsed ? label : undefined}
          className={cn(
            "group relative flex h-9 items-center gap-2.5 rounded-lg px-2.5 text-sm text-muted-foreground transition-colors hover:bg-muted hover:text-foreground [&_svg]:size-4 [&_svg]:shrink-0",
            "before:absolute before:top-2 before:bottom-2 before:-left-3 before:w-[3px] before:rounded-r-full before:bg-brand-gradient before:opacity-0 before:transition-opacity",
            "aria-[current=page]:bg-primary-subtle aria-[current=page]:font-medium aria-[current=page]:text-primary aria-[current=page]:before:opacity-100",
            "data-[status=active]:bg-primary-subtle data-[status=active]:font-medium data-[status=active]:text-primary data-[status=active]:before:opacity-100",
            muted && "text-muted-foreground/75",
            collapsed && "justify-center px-0 before:-left-2",
            className,
          )}
          {...props}
        >
          {children}
        </Component>
      </Tooltip>
    </li>
  );
}
