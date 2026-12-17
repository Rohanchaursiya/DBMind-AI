import { CircleAlert } from "lucide-react";
import { cn } from "../lib/cn";
import { Button } from "../primitives/Button";

type ErrorStateProps = {
  title?: string;
  description?: string;
  /** Shows a retry button when provided. */
  onRetry?: () => void;
  className?: string;
};

export function ErrorState({
  title = "Something went wrong",
  description = "Please try again.",
  onRetry,
  className,
}: ErrorStateProps) {
  return (
    <div
      role="alert"
      className={cn(
        "flex flex-col items-center gap-3 rounded-lg border border-destructive/30 bg-destructive/5 px-6 py-10 text-center",
        className,
      )}
    >
      <CircleAlert className="size-8 text-destructive" aria-hidden />
      <div className="grid gap-1">
        <h2 className="font-medium">{title}</h2>
        <p className="max-w-md text-sm text-muted-foreground">{description}</p>
      </div>
      {onRetry && (
        <Button variant="outline" size="sm" onClick={onRetry}>
          Try again
        </Button>
      )}
    </div>
  );
}
