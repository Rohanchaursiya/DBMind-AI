import { useConnections } from "../api/connections";
import { DatabaseSelector } from "./DatabaseSelector";

type CurrentDatabaseSelectorProps = {
  workspaceId: string;
  selectedId?: string | undefined;
  canAdd: boolean;
  onSelect: (connectionId: string) => void;
  onManage: () => void;
  onAdd: () => void;
};

/** Container: the selector fed by the workspace's connections. */
export function CurrentDatabaseSelector({ workspaceId, ...props }: CurrentDatabaseSelectorProps) {
  const connections = useConnections(workspaceId);
  if (!connections.data) {
    return null;
  }
  return <DatabaseSelector connections={connections.data} {...props} />;
}
