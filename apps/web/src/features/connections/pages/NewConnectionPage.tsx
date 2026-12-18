import { Cable } from "lucide-react";
import { Card, CardContent, PageHeader } from "@dbmind/ui";
import { useCreateConnection, useTestConnectionSettings } from "../api/connections";
import { ConnectionForm } from "../components/ConnectionForm";
import { newConnectionDefaults } from "../model/connection-form";

type NewConnectionPageProps = {
  workspaceId: string;
  onCreated: (connectionId: string) => void;
  onCancel: () => void;
};

export function NewConnectionPage({ workspaceId, onCreated, onCancel }: NewConnectionPageProps) {
  const create = useCreateConnection(workspaceId);
  const testSettings = useTestConnectionSettings(workspaceId);
  return (
    <div className="mx-auto grid max-w-3xl gap-6">
      <PageHeader
        title="Add a connection"
        icon={Cable}
        description="Use a read-only account. DBMind only reads metadata and statistics, and encrypts the password."
      />
      <Card>
        <CardContent>
          <ConnectionForm
            mode="create"
            defaultValues={newConnectionDefaults()}
            submitLabel="Add connection"
            onCancel={onCancel}
            onTest={(input) => testSettings.mutateAsync({ settings: input.settings })}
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
