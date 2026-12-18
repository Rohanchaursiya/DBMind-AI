import { Button, Logo } from "@dbmind/ui";
import { Link } from "@tanstack/react-router";
import { ArrowLeft } from "lucide-react";

export function NotFoundPage() {
  return (
    <div className="relative mx-auto grid max-w-lg animate-enter justify-items-center gap-5 py-20 text-center">
      <div
        aria-hidden
        className="pointer-events-none absolute inset-x-0 top-10 -z-10 h-48 bg-mesh blur-2xl"
      />
      <Logo compact />
      <p className="text-brand-gradient text-7xl font-semibold tracking-tighter">404</p>
      <div className="grid gap-1.5">
        <h1 className="text-xl font-semibold tracking-tight">Page not found</h1>
        <p className="text-muted-foreground">The page you are looking for does not exist, or has moved.</p>
      </div>
      <Button asChild>
        <Link to="/">
          <ArrowLeft aria-hidden /> Go to Overview
        </Link>
      </Button>
    </div>
  );
}
