import { useId } from "react";
import { cn } from "../lib/cn";

type ProgressRingProps = {
  /** 0 to 1. */
  value: number;
  /** Read out with the value, e.g. "Setup progress". */
  label: string;
  size?: number;
  className?: string;
  children?: React.ReactNode;
};

/** A circular progress indicator in the brand gradient, with optional content in the middle. */
export function ProgressRing({ value, label, size = 56, className, children }: ProgressRingProps) {
  const id = useId();
  const stroke = 5;
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;
  const clamped = Math.min(1, Math.max(0, value));
  return (
    <div
      role="progressbar"
      aria-label={label}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={Math.round(clamped * 100)}
      className={cn("relative inline-flex items-center justify-center", className)}
      style={{ width: size, height: size }}
    >
      <svg width={size} height={size} className="-rotate-90" aria-hidden>
        <defs>
          <linearGradient id={id} x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor="var(--gradient-from)" />
            <stop offset="1" stopColor="var(--gradient-to)" />
          </linearGradient>
        </defs>
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke="var(--muted)"
          strokeWidth={stroke}
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke={`url(#${id})`}
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={circumference * (1 - clamped)}
          className="transition-[stroke-dashoffset] duration-500 ease-out"
        />
      </svg>
      {children && <span className="absolute text-xs font-semibold tabular-nums">{children}</span>}
    </div>
  );
}
