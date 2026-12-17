import { LoaderCircle } from "lucide-react";
import { cn } from "../lib/cn";

type SpinnerProps = {
  className?: string;
  /** Accessible label; omit when the spinner sits next to visible text. */
  label?: string;
};

export function Spinner({ className, label }: SpinnerProps) {
  return (
    <LoaderCircle
      className={cn("size-4 animate-spin", className)}
      aria-hidden={label === undefined}
      aria-label={label}
      role={label === undefined ? undefined : "status"}
    />
  );
}
