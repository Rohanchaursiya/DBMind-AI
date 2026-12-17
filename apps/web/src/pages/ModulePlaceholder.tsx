import type { NavModule } from "../app/modules";

export function ModulePlaceholder({ module }: { module: NavModule }) {
  const Icon = module.icon;
  return (
    <div className="mx-auto max-w-3xl">
      <div className="flex items-center gap-3">
        <Icon className="size-6 text-indigo-600" aria-hidden />
        <h1 className="text-2xl font-semibold">{module.label}</h1>
        <span className="rounded-full bg-zinc-100 px-2 py-0.5 text-xs text-zinc-500">Phase {module.phase}</span>
      </div>
      <p className="mt-2 text-zinc-600">{module.description}</p>
    </div>
  );
}
