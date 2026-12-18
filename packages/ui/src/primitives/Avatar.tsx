import { cn } from "../lib/cn";

type AvatarProps = {
  name: string;
  className?: string;
};

/** Initials in a circle. Decorative: the name is always shown or announced elsewhere. */
export function Avatar({ name, className }: AvatarProps) {
  const initials = name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join("");
  return (
    <span
      aria-hidden
      className={cn(
        "inline-flex size-8 items-center justify-center rounded-full bg-brand-gradient text-xs font-semibold text-white shadow-sm",
        className,
      )}
    >
      {initials || "?"}
    </span>
  );
}
