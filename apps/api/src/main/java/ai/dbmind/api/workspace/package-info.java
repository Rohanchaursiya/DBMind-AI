/**
 * Workspaces: the tenant boundary. Everything a customer connects or configures belongs to exactly
 * one workspace. Other modules check access through {@link ai.dbmind.api.workspace.api.WorkspaceAccess}.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Workspace")
package ai.dbmind.api.workspace;
