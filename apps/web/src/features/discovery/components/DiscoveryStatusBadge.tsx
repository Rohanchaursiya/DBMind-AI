import { Badge, type BadgeProps, Spinner } from "@dbmind/ui";
import type { DiscoveryRun } from "../api/discovery";

const LABELS: Record<DiscoveryRun["status"], string> = {
  QUEUED: "Queued",
  RUNNING: "Discovering",
  SUCCEEDED: "Completed",
  FAILED: "Failed",
};

const TONES: Record<DiscoveryRun["status"], BadgeProps["tone"]> = {
  QUEUED: "neutral",
  RUNNING: "info",
  SUCCEEDED: "success",
  FAILED: "danger",
};

export function DiscoveryStatusBadge({ status }: { status: DiscoveryRun["status"] }) {
  return (
    <Badge tone={TONES[status]}>
      {status === "RUNNING" && <Spinner className="size-3" />}
      {LABELS[status]}
    </Badge>
  );
}
