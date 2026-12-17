import tailwindcss from "@tailwindcss/vite";
import react from "@vitejs/plugin-react";
import { fileURLToPath } from "node:url";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: { "@": fileURLToPath(new URL("./src", import.meta.url)) },
  },
  optimizeDeps: {
    // Pages loaded on demand pull these in late; pre-bundling them at startup avoids the dev server
    // re-optimizing and reloading the page the first time someone opens Schema Explorer.
    include: ["@xyflow/react", "elkjs/lib/elk-api", "html-to-image"],
  },
  server: {
    port: 5173,
    proxy: {
      "/api": "http://localhost:8080",
    },
  },
});
