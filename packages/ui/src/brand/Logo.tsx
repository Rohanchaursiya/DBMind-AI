import { useId } from "react";
import { cn } from "../lib/cn";

type LogoMarkProps = { className?: string; title?: string | undefined };

/**
 * The DBMind AI mark: a database cylinder whose top disc carries a neural node, filled with the
 * brand gradient. Decorative unless a title is given.
 */
export function LogoMark({ className, title }: LogoMarkProps) {
  const id = useId();
  const gradient = `${id}-g`;
  return (
    <svg
      viewBox="0 0 32 32"
      className={cn("size-8 shrink-0", className)}
      role={title ? "img" : undefined}
      aria-hidden={title ? undefined : true}
      aria-label={title}
    >
      <defs>
        <linearGradient id={gradient} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="var(--gradient-from)" />
          <stop offset="0.55" stopColor="var(--gradient-via)" />
          <stop offset="1" stopColor="var(--gradient-to)" />
        </linearGradient>
      </defs>
      <rect width="32" height="32" rx="9" fill={`url(#${gradient})`} />
      {/* cylinder body */}
      <path
        d="M9 11.5v9c0 1.9 3.1 3.5 7 3.5s7-1.6 7-3.5v-9"
        fill="none"
        stroke="white"
        strokeOpacity="0.95"
        strokeWidth="1.8"
        strokeLinecap="round"
      />
      <path
        d="M9 16c0 1.9 3.1 3.5 7 3.5s7-1.6 7-3.5"
        fill="none"
        stroke="white"
        strokeOpacity="0.6"
        strokeWidth="1.6"
        strokeLinecap="round"
      />
      {/* top disc */}
      <ellipse
        cx="16"
        cy="11.5"
        rx="7"
        ry="3.3"
        fill="white"
        fillOpacity="0.18"
        stroke="white"
        strokeWidth="1.8"
      />
      {/* neural node */}
      <circle cx="16" cy="11.5" r="1.6" fill="white" />
      <circle cx="12.2" cy="11" r="0.9" fill="white" fillOpacity="0.85" />
      <circle cx="19.8" cy="12" r="0.9" fill="white" fillOpacity="0.85" />
      <path d="M12.2 11 16 11.5 19.8 12" stroke="white" strokeWidth="0.9" strokeOpacity="0.85" />
    </svg>
  );
}

type LogoProps = {
  className?: string;
  /** Hide the wordmark, e.g. in a collapsed sidebar. */ compact?: boolean;
};

/** Mark plus wordmark. The wordmark is real text, so it is read as "DBMind AI". */
export function Logo({ className, compact = false }: LogoProps) {
  return (
    <span className={cn("inline-flex items-center gap-2.5", className)}>
      <LogoMark title={compact ? "DBMind AI" : undefined} />
      {!compact && (
        <span className="text-[15px] font-semibold tracking-tight">
          DBMind <span className="text-brand-gradient">AI</span>
        </span>
      )}
    </span>
  );
}
