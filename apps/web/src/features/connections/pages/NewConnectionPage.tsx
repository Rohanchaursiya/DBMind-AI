import { Card, CardContent, PageHeader } from "@dbmind/ui";
import { useCreateConnection } from "../api/connections";
import { ConnectionForm } from "../components/ConnectionForm";
import { newConnectionDefaults } from "../model/connection-form";

type NewConnectionPageProps = {
  workspaceId: string;
  onCreated: (connectionId: string) => void;
  onCancel: () => void;
};

export function NewConnectionPage({ workspaceId, onCreated, onCancel }: NewConnectionPageProps) {
  const create = useCreateConnection(workspaceId);
  return (
    <div className="mx-auto grid max-w-3xl gap-6">
      <PageHeader title="Add a connection" description="DBMind only reads metadata and statistics." />
      <Card>
        <CardContent>
          <ConnectionForm
            mode="create"
            defaultValues={newConnectionDefaults()}
            submitLabel="Add connection"
            onCancel={onCancel}
            onSubmit={async (input) => {
              const connection = await create.mutateAsync(input);
              onCreated(connection.id);
            }}
          />
        </CardContent>
      </Card>
    </div>
  );
}
