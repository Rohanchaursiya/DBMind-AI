import type { Meta, StoryObj } from "@storybook/react-vite";
import { useState } from "react";
import { ThemeToggle } from "./ThemeToggle";

const meta = {
  title: "Patterns/ThemeToggle",
  component: ThemeToggle,
  args: { theme: "light", onToggle: () => undefined },
} satisfies Meta<typeof ThemeToggle>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Light: Story = {};

export const Dark: Story = {
  args: { theme: "dark" },
  decorators: [
    (Story) => (
      <div className="dark rounded-lg bg-background p-6">
        <Story />
      </div>
    ),
  ],
};

/** Click to switch; the toolbar's Theme control switches the whole canvas. */
export const Interactive: Story = {
  render: function Render() {
    const [theme, setTheme] = useState<"light" | "dark">("light");
    return (
      <ThemeToggle
        theme={theme}
        onToggle={() => {
          setTheme(theme === "dark" ? "light" : "dark");
        }}
      />
    );
  },
};
