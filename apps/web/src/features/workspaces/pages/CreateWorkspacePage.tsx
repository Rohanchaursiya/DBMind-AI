import { cn } from "@dbmind/ui";
import { useCreateWorkspace, useWorkspaces } from "../api/workspaces";
import { WorkspaceNameForm } from "../components/WorkspaceNameForm";

type CreateWorkspacePageProps = {
  onCreated: (workspaceId: string) => void;
};

const STEPS = ["Workspace", "Connect a database"] as const;

export function CreateWorkspacePage({ onCreated }: CreateWorkspacePageProps) {
  const create = useCreateWorkspace();
  const existing = useWorkspaces();
  const isFirst = existing.data?.length === 0;

  return (
    <section className="grid gap-7">
      {isFirst && (
        <ol aria-label="Setup steps" className="flex items-center gap-2 text-xs font-medium">
          {STEPS.map((step, index) => (
            <li
              key={step}
              className="flex items-center gap-2"
              aria-current={index === 0 ? "step" : undefined}
            >
              <span
                className={cn(
                  "inline-flex size-5 items-center justify-center rounded-full text-[11px]",
                  index === 0 ? "bg-brand-gradient text-white" : "bg-muted text-muted-foreground",
                )}
              >
                {index + 1}
              </span>
              <span className={index === 0 ? "text-foreground" : "text-muted-foreground"}>{step}</span>
              {index < STEPS.length - 1 && <span aria-hidden className="h-px w-8 bg-border" />}
            </li>
          ))}
        </ol>
      )}
      <header className="grid gap-2">
        <h1 className="text-[28px] leading-tight font-semibold tracking-tight">
          {isFirst ? "Create your first workspace" : "Create a workspace"}
        </h1>
        <p className="text-muted-foreground">
          A workspace holds the databases of one team, product or environment. You can create more later.
        </p>
      </header>
      <WorkspaceNameForm
        submitLabel="Create workspace"
        description="For example: Payments, Analytics or Acme Production."
        onSubmit={async (name) => {
          const workspace = await create.mutateAsync(name);
          onCreated(workspace.id);
        }}
      />
    </section>
  );
}
