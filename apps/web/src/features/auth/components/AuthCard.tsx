import type { ReactNode } from "react";

type AuthCardProps = {
  title: string;
  description?: ReactNode;
  children: ReactNode;
  footer?: ReactNode;
};

/** The block every auth screen is built from, so they look and read the same. */
export function AuthCard({ title, description, children, footer }: AuthCardProps) {
  return (
    <section className="grid gap-7">
      <header className="grid gap-2">
        <h1 className="text-[28px] leading-tight font-semibold tracking-tight">{title}</h1>
        {description && <p className="text-muted-foreground">{description}</p>}
      </header>
      <div>{children}</div>
      {footer && <div className="text-sm text-muted-foreground">{footer}</div>}
    </section>
  );
}
