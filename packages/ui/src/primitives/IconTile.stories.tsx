import type { Meta, StoryObj } from "@storybook/react-vite";
import { Database } from "lucide-react";
import { IconTile } from "./IconTile";

const meta = { title: "Primitives/IconTile", component: IconTile, args: { icon: Database } } satisfies Meta<
  typeof IconTile
>;
export default meta;
type Story = StoryObj<typeof meta>;

export const Tones: Story = {
  render: (args) => (
    <div className="flex items-center gap-3">
      {(["brand", "primary", "neutral", "success", "warning", "danger", "info"] as const).map((tone) => (
        <IconTile key={tone} {...args} tone={tone} />
      ))}
    </div>
  ),
};
export const Sizes: Story = {
  render: (args) => (
    <div className="flex items-center gap-3">
      <IconTile {...args} size="sm" />
      <IconTile {...args} size="md" />
      <IconTile {...args} size="lg" tone="brand" />
    </div>
  ),
};
