import { Button, EmptyState } from "@dbmind/ui";
import { Link } from "@tanstack/react-router";
import { SearchX } from "lucide-react";

export function NotFoundPage() {
  return (
    <EmptyState
      icon={SearchX}
      title="Page not found"
      description="The page you are looking for does not exist."
      action={
        <Button asChild variant="outline">
          <Link to="/">Go to Overview</Link>
        </Button>
      }
    />
  );
}
