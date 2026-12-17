import { useWorkspace, useWorkspaces } from "../api/workspaces";
import { WorkspaceSwitcher } from "./WorkspaceSwitcher";

type CurrentWorkspaceSwitcherProps = {
  workspaceId: string;
  onSelect: (workspaceId: string) => void;
  onCreate: () => void;
};

/** Container: the switcher for the workspace in the URL. */
export function CurrentWorkspaceSwitcher({ workspaceId, onSelect, onCreate }: CurrentWorkspaceSwitcherProps) {
  const current = useWorkspace(workspaceId);
  const all = useWorkspaces();
  if (!current.data) {
    return null;
  }
  return (
    <WorkspaceSwitcher
      current={current.data}
      workspaces={all.data ?? [current.data]}
      onSelect={onSelect}
      onCreate={onCreate}
    />
  );
}
