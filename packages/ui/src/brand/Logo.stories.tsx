import type { Meta, StoryObj } from "@storybook/react-vite";
import { Logo, LogoMark } from "./Logo";

const meta = { title: "Brand/Logo", component: Logo } satisfies Meta<typeof Logo>;
export default meta;
type Story = StoryObj<typeof meta>;

export const Full: Story = {};
export const Compact: Story = { args: { compact: true } };
export const Mark: Story = { render: () => <LogoMark className="size-16" title="DBMind AI" /> };
