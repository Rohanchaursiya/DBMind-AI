import { Toaster as Sonner, toast } from "sonner";

/** Mount once at the app root, with the current theme. Show messages with the re-exported `toast`. */
export function Toaster({ theme = "light" }: { theme?: "light" | "dark" }) {
  return <Sonner position="bottom-right" richColors closeButton theme={theme} />;
}

export { toast };
