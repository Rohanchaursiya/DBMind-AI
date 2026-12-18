import { Button, Card, cn, ProgressRing } from "@dbmind/ui";
import { Check, PartyPopper } from "lucide-react";
import type { ReactNode } from "react";
import type { Step, StepId } from "../model/steps";

type GetStartedCardProps = {
  steps: readonly Step[];
  /** The call to action of each step that is not done; the app supplies the links. */
  actions: Partial<Record<StepId, ReactNode>>;
  onDismiss: () => void;
};

/** Presentational: the setup checklist, with the next step highlighted. */
export function GetStartedCard({ steps, actions, onDismiss }: GetStartedCardProps) {
  const done = steps.filter((step) => step.done).length;
  const next = steps.find((step) => !step.done);

  if (!next) {
    return (
      <Card variant="brand" aria-label="Setup complete" className="flex items-center gap-4 p-5">
        <span className="inline-flex size-10 items-center justify-center rounded-xl bg-brand-gradient text-white shadow-glow">
          <PartyPopper aria-hidden className="size-5" />
        </span>
        <div className="grid gap-0.5">
          <p className="font-semibold">You're all set</p>
          <p className="text-sm text-muted-foreground">
            Your database is connected, discovered and explored. Usage and performance insights arrive next.
          </p>
        </div>
        <Button variant="ghost" size="sm" className="ml-auto" onClick={onDismiss}>
          Dismiss
        </Button>
      </Card>
    );
  }

  return (
    <Card variant="brand" aria-label="Get started" className="relative overflow-hidden">
      <div aria-hidden className="pointer-events-none absolute inset-0 bg-mesh opacity-50" />
      <div className="relative grid gap-6 p-6 md:grid-cols-[auto_1fr]">
        <div className="flex items-start gap-4 md:w-64 md:flex-col">
          <ProgressRing value={done / steps.length} label="Setup progress" size={60}>
            {done}/{steps.length}
          </ProgressRing>
          <div className="grid gap-1">
            <h2 className="text-lg font-semibold tracking-tight">Get started with DBMind</h2>
            <p className="text-sm text-muted-foreground">
              Four short steps from an empty workspace to a mapped database.
            </p>
            <button
              type="button"
              onClick={onDismiss}
              className="mt-1 w-fit text-xs font-medium text-muted-foreground underline-offset-4 hover:text-foreground hover:underline"
            >
              Hide the setup guide
            </button>
          </div>
        </div>
        <ol className="grid gap-2">
          {steps.map((step, index) => {
            const current = step.id === next.id;
            return (
              <li
                key={step.id}
                aria-current={current ? "step" : undefined}
                className={cn(
                  "flex items-center gap-3 rounded-xl border bg-surface/80 p-3 backdrop-blur transition-colors",
                  current && "border-primary/40 shadow-sm",
                  step.done && "bg-transparent",
                )}
              >
                <span
                  className={cn(
                    "inline-flex size-7 shrink-0 items-center justify-center rounded-full text-xs font-semibold",
                    step.done
                      ? "bg-success text-white dark:text-background"
                      : current
                        ? "bg-brand-gradient text-white"
                        : "bg-muted text-muted-foreground",
                  )}
                >
                  {step.done ? <Check aria-label="Done" className="size-4" /> : index + 1}
                </span>
                <div className="grid min-w-0 gap-0.5">
                  <p className={cn("text-sm font-medium", step.done && "text-muted-foreground line-through")}>
                    {step.title}
                  </p>
                  {!step.done && <p className="text-xs text-muted-foreground">{step.description}</p>}
                </div>
                {current && actions[step.id] && <div className="ml-auto shrink-0">{actions[step.id]}</div>}
              </li>
            );
          })}
        </ol>
      </div>
    </Card>
  );
}
