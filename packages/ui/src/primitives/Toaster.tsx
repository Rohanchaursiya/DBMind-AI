import { Toaster as Sonner, toast } from "sonner";

/** Mount once at the app root. Show messages with the re-exported `toast`. */
export function Toaster() {
  return <Sonner position="bottom-right" richColors closeButton />;
}

export { toast };
