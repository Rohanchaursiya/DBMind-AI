import type { Meta, StoryObj } from "@storybook/react-vite";
import { Alert } from "./Alert";

const meta = {
  title: "Patterns/Alert",
  component: Alert,
  args: { title: "Check your email", children: "We sent a confirmation link to ann@example.com." },
} satisfies Meta<typeof Alert>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Info: Story = {};
export const Success: Story = { args: { tone: "success", title: "Email confirmed" } };
export const Warning: Story = { args: { tone: "warning", title: "Link expires soon" } };
export const Danger: Story = {
  args: {
    tone: "danger",
    title: "This link is invalid or has expired",
    children: "Request a new one below.",
  },
};
