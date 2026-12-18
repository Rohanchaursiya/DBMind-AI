import { Badge, Button, IconTile } from "@dbmind/ui";
import { Link } from "@tanstack/react-router";
import { ArrowRight, Check, Sparkles } from "lucide-react";
import type { NavigationItem, PreviewStyle } from "../navigation";
import { workspaceLayoutRoute } from "../routes/root";

/** A module that is coming: what it will do, a glimpse of it, and something useful to do meanwhile. */
export function ModulePlaceholderPage({ item }: { item: NavigationItem }) {
  const { workspaceId } = workspaceLayoutRoute.useParams();
  const { db } = workspaceLayoutRoute.useSearch();
  return (
    <div className="mx-auto grid max-w-5xl gap-8">
      <section className="relative overflow-hidden rounded-2xl border bg-surface p-8 shadow-sm sm:p-10">
        <div aria-hidden className="pointer-events-none absolute inset-0 bg-mesh opacity-70" />
        <div className="relative grid gap-5 sm:max-w-2xl">
          <div className="flex items-center gap-3">
            <IconTile icon={item.icon} tone="brand" size="lg" />
            <Badge tone="primary" dot>
              Coming in Phase {item.phase}
            </Badge>
          </div>
          <div className="grid gap-2">
            <h1 className="text-display font-semibold">{item.label}</h1>
            <p className="text-base text-muted-foreground">{item.description}</p>
          </div>
          <ul className="grid gap-2.5 sm:grid-cols-3">
            {item.highlights.map((highlight) => (
              <li
                key={highlight}
                className="flex items-start gap-2 rounded-xl border bg-surface/80 p-3 text-sm shadow-xs backdrop-blur"
              >
                <Check aria-hidden className="mt-0.5 size-4 shrink-0 text-primary" />
                {highlight}
              </li>
            ))}
          </ul>
          <div className="flex flex-wrap items-center gap-3 pt-1">
            <Button asChild>
              <Link to="/w/$workspaceId/schema" params={{ workspaceId }} search={db ? { db } : {}}>
                Explore your schema meanwhile <ArrowRight aria-hidden />
              </Link>
            </Button>
            <span className="flex items-center gap-1.5 text-sm text-muted-foreground">
              <Sparkles aria-hidden className="size-4 text-accent" /> Built on the data DBMind already
              collects
            </span>
          </div>
        </div>
      </section>

      <section aria-label={`Preview of ${item.label}`} className="relative">
        <p className="mb-3 text-[11px] font-semibold tracking-wider text-muted-foreground uppercase">
          Preview
        </p>
        <div className="relative overflow-hidden rounded-2xl border bg-surface p-6 shadow-sm">
          <Preview style={item.preview} />
          <div
            aria-hidden
            className="pointer-events-none absolute inset-x-0 bottom-0 h-2/3 bg-linear-to-t from-surface via-surface/80 to-transparent"
          />
        </div>
      </section>
    </div>
  );
}

/** Illustrative, not data: soft shapes that suggest the module's main view. */
function Preview({ style }: { style: PreviewStyle }) {
  switch (style) {
    case "chart":
      return (
        <div aria-hidden className="grid gap-5">
          <div className="grid grid-cols-3 gap-4">
            {[0, 1, 2].map((i) => (
              <div key={i} className="grid gap-2 rounded-xl border p-4">
                <div className="h-2.5 w-20 rounded-full bg-muted" />
                <div className="h-6 w-24 rounded-md bg-primary-subtle" />
              </div>
            ))}
          </div>
          <svg viewBox="0 0 600 160" className="h-40 w-full">
            <defs>
              <linearGradient id="preview-area" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0" stopColor="var(--chart-1)" stopOpacity="0.35" />
                <stop offset="1" stopColor="var(--chart-1)" stopOpacity="0" />
              </linearGradient>
            </defs>
            <path
              d="M0 120 C60 100 90 60 150 70 S240 120 300 90 390 30 450 45 540 90 600 60 V160 H0Z"
              fill="url(#preview-area)"
            />
            <path
              d="M0 120 C60 100 90 60 150 70 S240 120 300 90 390 30 450 45 540 90 600 60"
              fill="none"
              stroke="var(--chart-1)"
              strokeWidth="2.5"
            />
            <path
              d="M0 140 C80 130 120 110 180 115 S300 135 360 120 470 95 600 105"
              fill="none"
              stroke="var(--chart-3)"
              strokeWidth="2"
              strokeDasharray="5 5"
            />
          </svg>
        </div>
      );
    case "chat":
      return (
        <div aria-hidden className="grid gap-3">
          <div className="ml-auto max-w-sm rounded-2xl rounded-br-sm bg-brand-gradient px-4 py-2.5 text-sm text-white">
            Which customers ordered the most last month?
          </div>
          <div className="max-w-md rounded-2xl rounded-bl-sm border bg-muted/50 p-4">
            <div className="mb-2 h-2.5 w-48 rounded-full bg-muted-foreground/25" />
            <pre className="rounded-lg bg-surface p-3 font-mono text-xs text-muted-foreground">
              {"SELECT c.email, count(*)\nFROM orders o JOIN customers c …"}
            </pre>
          </div>
        </div>
      );
    case "timeline":
      return (
        <ol aria-hidden className="grid gap-4 border-l-2 border-muted pl-5">
          {["bg-destructive", "bg-warning", "bg-success", "bg-primary"].map((tone, i) => (
            <li key={tone} className="relative grid gap-1.5">
              <span
                className={`absolute top-1 -left-[27px] size-3 rounded-full ring-4 ring-surface ${tone}`}
              />
              <div className="h-2.5 rounded-full bg-muted" style={{ width: `${String(40 + i * 12)}%` }} />
              <div className="h-2 w-1/4 rounded-full bg-muted/70" />
            </li>
          ))}
        </ol>
      );
    case "table":
      return (
        <div aria-hidden className="overflow-hidden rounded-xl border">
          <div className="grid grid-cols-4 gap-4 border-b bg-muted/60 px-4 py-3">
            {[0, 1, 2, 3].map((i) => (
              <div key={i} className="h-2 w-16 rounded-full bg-muted-foreground/25" />
            ))}
          </div>
          {[0, 1, 2, 3, 4].map((row) => (
            <div key={row} className="grid grid-cols-4 items-center gap-4 border-b px-4 py-3.5 last:border-0">
              <div className="h-2.5 w-28 rounded-full bg-muted" />
              <div className="h-2.5 w-14 rounded-full bg-muted" />
              <div className="h-5 w-16 rounded-full bg-primary-subtle" />
              <div className="h-2.5 w-20 rounded-full bg-muted" />
            </div>
          ))}
        </div>
      );
  }
}
