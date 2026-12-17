import type { Preview } from "@storybook/react-vite";
import "./storybook.css";

const preview: Preview = {
  parameters: {
    layout: "padded",
    // Fail the a11y panel loudly: accessibility violations are treated as bugs.
    a11y: { test: "error" },
  },
};

export default preview;
