import { EmptyState, ErrorState, PageHeader, Skeleton } from "@dbmind/ui";
import { Cable } from "lucide-react";
import type { ReactNode } from "react";
import { errorMessage } from "@/shared/api/error-messages";
import { type Connection, useConnections } from "../api/connections";
import { ConnectionTable } from "../components/ConnectionTable";

type ConnectionsPageProps = {
  workspaceId: string;
  /** Shown to admins and owners, e.g. an "Add connection" button. */
  addAction?: ReactNode;
  renderName: (connection: Connection) => ReactNode;
};

export function ConnectionsPage({ workspaceId, addAction, renderName }: ConnectionsPageProps) {
  const connections = useConnections(workspaceId);

  return (
    <div className="mx-auto grid max-w-5xl gap-6">
      <PageHeader
        title="Database connections"
        icon={Cable}
        description="Connect databases with read-only accounts. Passwords are encrypted and never shown again."
        actions={connections.data?.length ? addAction : undefined}
      />
      {connections.isPending && <Skeleton className="h-48" />}
      {connections.isError && (
        <ErrorState
          description={errorMessage(connections.error)}
          onRetry={() => void connections.refetch()}
        />
      )}
      {connections.data?.length === 0 && (
        <EmptyState
          icon={Cable}
          title="No databases connected yet"
          description="Connect PostgreSQL or MongoDB with a read-only account to start exploring."
          action={addAction}
        />
      )}
      {connections.data && connections.data.length > 0 && (
        <ConnectionTable connections={connections.data} renderName={renderName} />
      )}
    </div>
  );
}
