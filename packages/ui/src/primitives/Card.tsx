import type { ComponentProps } from "react";
import { cn } from "../lib/cn";

const CARD_VARIANTS = {
  /** The default: a surface lifted slightly off the page. */
  raised: "border bg-surface shadow-sm",
  /** Sits flat on the page, for secondary groupings. */
  flat: "border bg-surface/60",
  /** A gradient edge, for the one card on a page that matters most. */
  brand: "border-brand-gradient shadow-md",
} as const;

type CardProps = ComponentProps<"section"> & { variant?: keyof typeof CARD_VARIANTS };

/** Compose a card from its parts: Card > CardHeader (CardTitle, CardDescription) > CardContent > CardFooter. */
export function Card({ className, variant = "raised", ...props }: CardProps) {
  return <section className={cn("rounded-xl", CARD_VARIANTS[variant], className)} {...props} />;
}

export function CardHeader({ className, ...props }: ComponentProps<"header">) {
  return <header className={cn("flex flex-col gap-1.5 p-5 pb-0", className)} {...props} />;
}

export function CardTitle({ className, children, ...props }: ComponentProps<"h2">) {
  return (
    <h2 className={cn("text-base font-semibold tracking-tight", className)} {...props}>
      {children}
    </h2>
  );
}

export function CardDescription({ className, ...props }: ComponentProps<"p">) {
  return <p className={cn("text-sm text-muted-foreground", className)} {...props} />;
}

export function CardContent({ className, ...props }: ComponentProps<"div">) {
  return <div className={cn("p-5", className)} {...props} />;
}

export function CardFooter({ className, ...props }: ComponentProps<"footer">) {
  return (
    <footer
      className={cn("flex items-center gap-2 rounded-b-xl border-t bg-muted/30 px-5 py-3", className)}
      {...props}
    />
  );
}
