import { Check } from "lucide-react";
import type { Capability } from "../api/connections";
import { CAPABILITY_LABELS } from "../model/labels";

/** What DBMind can do with the account's permissions. */
export function CapabilityList({ capabilities }: { capabilities: readonly Capability[] }) {
  return (
    <ul className="grid gap-1 text-sm sm:grid-cols-2" aria-label="What DBMind can do">
      {capabilities.map((capability) => (
        <li key={capability} className="flex items-center gap-2">
          <Check aria-hidden className="size-4 text-success" />
          {CAPABILITY_LABELS[capability]}
        </li>
      ))}
    </ul>
  );
}
