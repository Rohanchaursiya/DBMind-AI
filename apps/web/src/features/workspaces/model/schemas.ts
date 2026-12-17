import { z } from "zod";

// Mirrors WorkspaceInput in the API contract.
export const workspaceNameSchema = z.object({
  name: z.string().trim().min(1, "Enter a name.").max(80, "Use at most 80 characters."),
});
export type WorkspaceNameValues = z.infer<typeof workspaceNameSchema>;
