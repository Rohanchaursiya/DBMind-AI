import { Settings } from "lucide-react";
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
import { errorMessage } from "@/shared/api/error-messages";
import { type WorkspaceRole, useDeleteWorkspace, useRenameWorkspace, useWorkspace } from "../api/workspaces";
import { WorkspaceNameForm } from "../components/WorkspaceNameForm";

type WorkspaceSettingsPageProps = {
  workspaceId: string;
  onDeleted: () => void;
};

const canRename = (role: WorkspaceRole) => role === "OWNER" || role === "ADMIN";

export function WorkspaceSettingsPage({ workspaceId, onDeleted }: WorkspaceSettingsPageProps) {
  const workspace = useWorkspace(workspaceId);
  const rename = useRenameWorkspace(workspaceId);
  const remove = useDeleteWorkspace(workspaceId);

  if (workspace.isPending) {
    return <Skeleton className="mx-auto h-64 max-w-3xl" />;
  }
  if (workspace.isError) {
    return (
      <ErrorState description={errorMessage(workspace.error)} onRetry={() => void workspace.refetch()} />
    );
  }
  const { name, role } = workspace.data;

  return (
    <div className="mx-auto grid max-w-3xl gap-6">
      <PageHeader title="Settings" icon={Settings} description="Name and manage this workspace." />

      <Card>
        <CardHeader>
          <CardTitle>General</CardTitle>
          {!canRename(role) && (
            <CardDescription>Only owners and admins can rename this workspace.</CardDescription>
          )}
        </CardHeader>
        <CardContent>
          {canRename(role) ? (
            <WorkspaceNameForm
              key={name}
              submitLabel="Save"
              defaultName={name}
              onSubmit={async (newName) => {
                await rename.mutateAsync(newName);
                toast.success("Workspace renamed.");
              }}
            />
          ) : (
            <p className="text-sm">{name}</p>
          )}
        </CardContent>
      </Card>

      {role === "OWNER" && (
        <Card className="border-destructive/40">
          <CardHeader>
            <CardTitle>Delete workspace</CardTitle>
            <CardDescription>
              Permanently deletes this workspace with its connections, schemas and history. This cannot be
              undone.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <ConfirmDialog
              trigger={<Button variant="destructive">Delete workspace</Button>}
              title={`Delete ${name}?`}
              description="Everything in this workspace is deleted permanently."
              confirmLabel="Delete workspace"
              destructive
              confirmationText={name}
              onConfirm={async () => {
                await remove.mutateAsync();
                onDeleted();
              }}
            />
          </CardContent>
        </Card>
      )}
    </div>
  );
}
