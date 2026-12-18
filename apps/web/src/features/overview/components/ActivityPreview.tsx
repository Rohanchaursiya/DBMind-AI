import { Badge, EmptyState } from "@dbmind/ui";
import { LineChart } from "lucide-react";

/** Presentational: what this page will show once activity is collected. */
export function ActivityPreview() {
  return (
    <EmptyState
      icon={LineChart}
      title="Activity and trends"
      description="Query volume, slow queries, and size and connection trends over time arrive with usage intelligence."
      action={<Badge tone="primary">Phase 2</Badge>}
    />
  );
}
