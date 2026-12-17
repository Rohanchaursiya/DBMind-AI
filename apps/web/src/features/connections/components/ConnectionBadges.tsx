import { Badge, type BadgeProps } from "@dbmind/ui";
import type { Connection, Environment } from "../api/connections";
import { ENVIRONMENT_LABELS, STATUS_LABELS } from "../model/labels";

const STATUS_TONES: Record<Connection["status"], BadgeProps["tone"]> = {
  PENDING: "neutral",
  CONNECTED: "success",
  FAILED: "danger",
  DISCONNECTED: "warning",
};

export function ConnectionStatusBadge({ status }: { status: Connection["status"] }) {
  return <Badge tone={STATUS_TONES[status]}>{STATUS_LABELS[status]}</Badge>;
}

export function EnvironmentBadge({ environment }: { environment: Environment }) {
  return (
    <Badge tone={environment === "PRODUCTION" ? "warning" : "neutral"}>
      {ENVIRONMENT_LABELS[environment]}
    </Badge>
  );
}
