import { Badge, IconTile } from "@dbmind/ui";
import { LineChart } from "lucide-react";

/** Presentational: a glimpse of the activity charts coming with usage intelligence. */
export function ActivityPreview() {
  return (
    <section
      aria-label="Activity and trends"
      className="relative overflow-hidden rounded-xl border bg-surface shadow-sm"
    >
      <svg
        aria-hidden
        viewBox="0 0 800 180"
        preserveAspectRatio="none"
        className="h-44 w-full opacity-60 blur-[2px] saturate-50"
      >
        <defs>
          <linearGradient id="activity-teaser" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="var(--chart-1)" stopOpacity="0.4" />
            <stop offset="1" stopColor="var(--chart-1)" stopOpacity="0" />
          </linearGradient>
        </defs>
        <path
          d="M0 130 C80 110 120 70 200 80 S320 140 400 100 520 30 600 50 720 110 800 70 V180 H0Z"
          fill="url(#activity-teaser)"
        />
        <path
          d="M0 130 C80 110 120 70 200 80 S320 140 400 100 520 30 600 50 720 110 800 70"
          fill="none"
          stroke="var(--chart-1)"
          strokeWidth="3"
        />
        <path
          d="M0 150 C100 140 160 120 240 128 S400 150 480 132 620 100 800 115"
          fill="none"
          stroke="var(--chart-3)"
          strokeWidth="2"
          strokeDasharray="6 6"
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center gap-3 bg-surface/40 px-6 text-center backdrop-blur-[1px]">
        <IconTile icon={LineChart} tone="brand" />
        <div className="grid gap-1">
          <p className="flex items-center justify-center gap-2 font-semibold">
            Activity and trends <Badge tone="primary">Phase 2</Badge>
          </p>
          <p className="max-w-md text-sm text-muted-foreground">
            Query volume, slow queries, and size and connection trends over time arrive with usage
            intelligence.
          </p>
        </div>
      </div>
    </section>
  );
}
