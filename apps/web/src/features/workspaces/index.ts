// Public API of the workspaces feature.
export { CreateWorkspacePage } from "./pages/CreateWorkspacePage";
export { WorkspaceSettingsPage } from "./pages/WorkspaceSettingsPage";
export { CurrentWorkspaceSwitcher } from "./components/CurrentWorkspaceSwitcher";
export {
  fetchWorkspace,
  fetchWorkspaces,
  useCanContribute,
  useCanManageWorkspace,
  type Workspace,
} from "./api/workspaces";
export { preferredWorkspace, rememberWorkspace } from "./model/last-workspace";
