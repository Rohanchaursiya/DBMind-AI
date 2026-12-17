-- Who created an organization: a user's workspaces live in the organization they created.
-- (Organization membership and invitations arrive with Team & Access.)
ALTER TABLE organizations ADD COLUMN created_by uuid REFERENCES users (id) ON DELETE SET NULL;
CREATE UNIQUE INDEX organizations_created_by_uq ON organizations (created_by);

-- Workspace names are unique within an organization, ignoring case.
CREATE UNIQUE INDEX workspaces_org_name_uq ON workspaces (organization_id, lower(name));
CREATE INDEX workspace_members_user_idx ON workspace_members (user_id);
