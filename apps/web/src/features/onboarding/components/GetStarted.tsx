import type { ReactNode } from "react";
import { useConnections } from "@/features/connections";
import { useSchemaSummary } from "@/features/schema-explorer";
import { dismissOnboarding, useOnboardingFlags } from "@/shared/preferences/onboarding";
import { setupSteps, type StepId } from "../model/steps";
import { GetStartedCard } from "./GetStartedCard";

type GetStartedProps = {
  workspaceId: string;
  /** The database the steps are about: the selected one, else the first. */
  connectionId?: string | undefined;
  /** Links for each step's call to action, given the connection the steps are about. */
  actions: (connectionId: string | undefined) => Partial<Record<StepId, ReactNode>>;
};

/** The setup guide for a workspace, until it is complete and dismissed. */
export function GetStarted({ workspaceId, connectionId, actions }: GetStartedProps) {
  const connections = useConnections(workspaceId);
  const { explored, dismissed } = useOnboardingFlags(workspaceId);
  const subject =
    connections.data?.find((connection) => connection.id === connectionId) ?? connections.data?.[0];
  const summary = useSchemaSummary({ workspaceId, connectionId: subject?.id ?? "" }, subject !== undefined);

  if (dismissed || connections.isPending) return null;
  const steps = setupSteps({
    hasConnection: subject !== undefined,
    connected: subject?.status === "CONNECTED",
    discovered: subject !== undefined && summary.data?.snapshot !== undefined,
    explored,
  });
  return (
    <GetStartedCard
      steps={steps}
      actions={actions(subject?.id)}
      onDismiss={() => {
        dismissOnboarding(workspaceId);
      }}
    />
  );
}
