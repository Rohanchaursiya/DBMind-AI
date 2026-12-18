import {
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  ConfirmDialog,
  ErrorState,
  PageHeader,
  Skeleton,
  toast,
} from "@dbmind/ui";
import type { ReactNode } from "react";
import { errorMessage } from "@/shared/api/error-messages";
import {
  useConnection,
  useDeleteConnection,
  useTestConnectionSettings,
  useTestSavedConnection,
  useUpdateConnection,
} from "../api/connections";
import { ConnectionStatusBadge, EnvironmentBadge } from "../components/ConnectionBadges";
import { EngineMark } from "../components/EngineMark";
import { ConnectionForm } from "../components/ConnectionForm";
import { LastTestCard } from "../components/LastTestCard";
import { editDefaults } from "../model/connection-form";
import { DATABASE_LABELS } from "../model/labels";

type EditConnectionPageProps = {
  workspaceId: string;
  connectionId: string;
  canManage: boolean;
  /** Leaving without deleting (e.g. Cancel). */
  onDone: () => void;
  /** After the connection was deleted; defaults to `onDone`. */
  onDeleted?: () => void;
  /** Extra sections from other features (e.g. discovery), shown under the connection test. */
  children?: ReactNode;
};

export function EditConnectionPage({
  workspaceId,
  connectionId,
  canManage,
  onDone,
  onDeleted = onDone,
  children,
}: EditConnectionPageProps) {
  const connection = useConnection(workspaceId, connectionId);
  const update = useUpdateConnection(workspaceId, connectionId);
  const remove = useDeleteConnection(workspaceId, connectionId);
  const testSaved = useTestSavedConnection(workspaceId, connectionId);
  const testSettings = useTestConnectionSettings(workspaceId);

  if (connection.isPending) {
    return <Skeleton className="mx-auto h-96 max-w-3xl" />;
  }
  if (connection.isError) {
    return (
      <ErrorState description={errorMessage(connection.error)} onRetry={() => void connection.refetch()} />
    );
  }
  const current = connection.data;

  return (
    <div className="mx-auto grid max-w-3xl gap-6">
      <PageHeader
        title={current.name}
        eyebrow="Connection"
        description={`${DATABASE_LABELS[current.type]} · ${current.endpoint.hosts ?? ""}`}
        meta={
          <>
            <ConnectionStatusBadge status={current.status} />
            <EnvironmentBadge environment={current.environment} />
          </>
        }
        actions={<EngineMark type={current.type} className="size-11 text-sm" />}
      />
      <LastTestCard
        connection={current}
        testing={testSaved.isPending}
        onTest={() => {
          testSaved.mutate();
        }}
      />
      {children}
      {canManage ? (
        <>
          <Card>
            <CardContent>
              <ConnectionForm
                key={current.updatedAt}
                mode="edit"
                defaultValues={editDefaults(current)}
                submitLabel="Save changes"
                onCancel={onDone}
                onTest={(input) => testSettings.mutateAsync({ settings: input.settings, connectionId })}
                onSubmit={async (input) => {
                  await update.mutateAsync(input);
                  toast.success("Connection saved.");
                }}
              />
            </CardContent>
          </Card>
          <Card className="border-destructive/40">
            <CardHeader>
              <CardTitle>Delete connection</CardTitle>
              <CardDescription>
                Removes the connection, its stored credentials and everything collected from it.
              </CardDescription>
            </CardHeader>
            <CardContent>
              <ConfirmDialog
                trigger={<Button variant="destructive">Delete connection</Button>}
                title={`Delete ${current.name}?`}
                description="The database itself is not touched; only DBMind's connection to it is removed."
                confirmLabel="Delete connection"
                destructive
                onConfirm={async () => {
                  await remove.mutateAsync();
                  onDeleted();
                }}
              />
            </CardContent>
          </Card>
        </>
      ) : (
        <p className="text-sm text-muted-foreground">Only owners and admins can change connections.</p>
      )}
    </div>
  );
}
