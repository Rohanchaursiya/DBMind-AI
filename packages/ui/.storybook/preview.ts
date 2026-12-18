import type { Preview } from "@storybook/react-vite";
import "./storybook.css";

const preview: Preview = {
  // A toolbar switch to review every story (and its accessibility check) in both themes.
  globalTypes: {
    theme: {
      description: "Colour theme",
      toolbar: {
        title: "Theme",
        icon: "mirror",
        items: [
          { value: "light", title: "Light", icon: "sun" },
          { value: "dark", title: "Dark", icon: "moon" },
        ],
        dynamicTitle: true,
      },
    },
  },
  initialGlobals: { theme: "light" },
  decorators: [
    (Story, context) => {
      const dark = context.globals.theme === "dark";
      document.documentElement.classList.toggle("dark", dark);
      document.documentElement.style.colorScheme = dark ? "dark" : "light";
      return Story();
    },
  ],
  parameters: {
    layout: "padded",
    // Fail the a11y panel loudly: accessibility violations are treated as bugs.
    a11y: { test: "error" },
  },
};

export default preview;
