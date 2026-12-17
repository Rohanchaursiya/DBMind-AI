import { Badge, EmptyState, PageHeader } from "@dbmind/ui";
import type { NavigationItem } from "../navigation";

export function ModulePlaceholderPage({ item }: { item: NavigationItem }) {
  return (
    <div className="mx-auto grid max-w-4xl gap-6">
      <PageHeader
        title={item.label}
        description={item.description}
        actions={<Badge tone="primary">Phase {item.phase}</Badge>}
      />
      <EmptyState
        icon={item.icon}
        title="Not built yet"
        description={`This module arrives in Phase ${String(item.phase)}.`}
      />
    </div>
  );
}
