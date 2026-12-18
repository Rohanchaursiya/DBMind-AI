import { Toaster } from "@dbmind/ui";
import { QueryClientProvider } from "@tanstack/react-query";
import { RouterProvider } from "@tanstack/react-router";
import { useState } from "react";
import { createQueryClient } from "@/shared/api/query-client";
import { useTheme } from "@/shared/theme";
import { createAppRouter } from "./router";

/** Composition root: creates the app-wide services once and wires them together. */
function createServices() {
  // The query client is created before the router, so it reaches the router through this holder.
  const services: { router?: ReturnType<typeof createAppRouter> } = {};
  const queryClient = createQueryClient({
    onSessionEnded: () => {
      const router = services.router;
      if (router && router.state.location.pathname !== "/login") {
        void router.navigate({ to: "/login", search: { redirect: router.state.location.href } });
      }
    },
  });
  const router = createAppRouter(queryClient);
  services.router = router;
  return { queryClient, router };
}

export function App() {
  const [{ queryClient, router }] = useState(createServices);
  const { theme } = useTheme();

  return (
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
      <Toaster theme={theme} />
    </QueryClientProvider>
  );
}
