import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@dbmind/ui";
import { useCreateWorkspace, useWorkspaces } from "../api/workspaces";
import { WorkspaceNameForm } from "../components/WorkspaceNameForm";

type CreateWorkspacePageProps = {
  onCreated: (workspaceId: string) => void;
};

export function CreateWorkspacePage({ onCreated }: CreateWorkspacePageProps) {
  const create = useCreateWorkspace();
  const existing = useWorkspaces();
  const isFirst = existing.data?.length === 0;

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-xl">
          {isFirst ? "Create your first workspace" : "Create a workspace"}
        </CardTitle>
        <CardDescription>
          A workspace holds the databases of one team, product or environment. You can create more later.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <WorkspaceNameForm
          submitLabel="Create workspace"
          description="For example: Payments, Analytics or Acme Production."
          onSubmit={async (name) => {
            const workspace = await create.mutateAsync(name);
            onCreated(workspace.id);
          }}
        />
      </CardContent>
    </Card>
  );
}
