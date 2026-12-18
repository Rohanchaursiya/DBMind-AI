import { Badge, Logo, ThemeToggle } from "@dbmind/ui";
import { Link, Outlet } from "@tanstack/react-router";
import { GitBranch, KeyRound, Link2, ShieldCheck, Sparkles, Workflow } from "lucide-react";
import { useTheme } from "@/shared/theme";

/** Sign-up, sign-in and email flows: the form on the left, what DBMind does on the right. */
export function AuthLayout() {
  const { theme, toggleTheme } = useTheme();
  return (
    <div className="grid min-h-full lg:grid-cols-[minmax(0,1fr)_minmax(0,1.1fr)]">
      <div className="flex flex-col px-6 py-6 sm:px-10">
        <header className="flex items-center justify-between">
          <Link to="/" aria-label="DBMind AI home">
            <Logo />
          </Link>
          <ThemeToggle theme={theme} onToggle={toggleTheme} />
        </header>
        <main className="mx-auto flex w-full max-w-sm flex-1 animate-enter flex-col justify-center py-12">
          <Outlet />
        </main>
        <footer className="flex items-center gap-2 text-xs text-muted-foreground">
          <ShieldCheck aria-hidden className="size-4 text-success" />
          Read-only by design. DBMind never writes to your databases.
        </footer>
      </div>
      <BrandPanel />
    </div>
  );
}

const VALUES = [
  {
    icon: Workflow,
    title: "See every structure",
    text: "ER diagrams for Postgres and MongoDB, discovered for you.",
  },
  {
    icon: GitBranch,
    title: "Know what changed",
    text: "Every schema change, with the breaking ones flagged.",
  },
  { icon: Sparkles, title: "Ask, don't dig", text: "Usage, performance and an AI assistant are on the way." },
];

/** Decorative and descriptive: hidden from assistive tech except its text. */
function BrandPanel() {
  return (
    <aside className="relative hidden overflow-hidden bg-[oklch(0.17_0.05_280)] p-12 text-white lg:flex lg:flex-col lg:justify-between">
      <div
        aria-hidden
        className="absolute inset-0 bg-[radial-gradient(at_20%_15%,oklch(0.55_0.25_280/0.7),transparent_55%),radial-gradient(at_90%_20%,oklch(0.6_0.25_330/0.55),transparent_50%),radial-gradient(at_60%_95%,oklch(0.6_0.17_230/0.45),transparent_55%)]"
      />
      <div
        aria-hidden
        className="absolute inset-0 bg-[linear-gradient(to_right,oklch(1_0_0/0.05)_1px,transparent_1px),linear-gradient(to_bottom,oklch(1_0_0/0.05)_1px,transparent_1px)] [mask-image:radial-gradient(ellipse_at_center,black,transparent_75%)] bg-size-[40px_40px]"
      />

      <div className="relative grid max-w-lg gap-4">
        <Badge className="w-fit bg-white/10 text-white ring-white/20">Database intelligence</Badge>
        <h2 className="text-[40px] leading-[1.1] font-semibold tracking-tight">
          Understand every database you run.
        </h2>
        <p className="text-base text-white/75">
          Connect read-only, and DBMind maps your schemas, tracks what changes and tells you what matters.
        </p>
      </div>

      <ProductMock />

      <ul className="relative grid gap-5 sm:grid-cols-3">
        {VALUES.map(({ icon: Icon, title, text }) => (
          <li key={title} className="grid gap-1.5">
            <Icon aria-hidden className="size-5 text-white/90" />
            <p className="font-medium">{title}</p>
            <p className="text-sm text-white/65">{text}</p>
          </li>
        ))}
      </ul>
    </aside>
  );
}

/** A glimpse of the product: two tables and a relationship, plus a metric. */
function ProductMock() {
  return (
    <div aria-hidden className="relative mx-auto my-10 h-56 w-full max-w-md">
      <MockTable className="top-0 left-0" name="orders" rows={["id", "customer_id", "total"]} keyRow={1} />
      <MockTable className="right-0 bottom-0" name="customers" rows={["id", "email", "plan"]} keyRow={0} />
      <svg className="absolute inset-0 size-full" viewBox="0 0 400 224" fill="none">
        <path
          d="M170 62 C 250 62, 220 160, 238 160"
          stroke="white"
          strokeOpacity="0.7"
          strokeWidth="1.5"
          strokeDasharray="4 4"
        />
        <circle cx="238" cy="160" r="3" fill="white" />
      </svg>
      <div className="absolute top-6 right-2 flex animate-[enter_0.6s_ease-out_0.2s_both] items-center gap-2 rounded-xl border border-white/15 bg-white/10 px-3 py-2 text-sm shadow-lg backdrop-blur-md">
        <Link2 className="size-4" /> customer_id → customers.id
      </div>
    </div>
  );
}

function MockTable({
  name,
  rows,
  keyRow,
  className,
}: {
  name: string;
  rows: string[];
  keyRow: number;
  className: string;
}) {
  return (
    <div
      className={`absolute w-44 overflow-hidden rounded-xl border border-white/15 bg-white/10 shadow-2xl backdrop-blur-md ${className}`}
    >
      <div className="flex items-center justify-between border-b border-white/10 bg-white/10 px-3 py-2 text-sm font-semibold">
        {name}
        <span className="text-[10px] font-normal text-white/60">table</span>
      </div>
      {rows.map((row, i) => (
        <div key={row} className="flex items-center gap-2 px-3 py-1.5 font-mono text-xs text-white/85">
          {i === keyRow ? <KeyRound className="size-3 text-amber-300" /> : <span className="size-3" />}
          {row}
        </div>
      ))}
    </div>
  );
}
