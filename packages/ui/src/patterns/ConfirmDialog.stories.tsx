import type { Meta, StoryObj } from "@storybook/react-vite";
import { Button } from "../primitives/Button";
import { ConfirmDialog } from "./ConfirmDialog";

const meta = {
  title: "Patterns/ConfirmDialog",
  component: ConfirmDialog,
  args: {
    trigger: <Button variant="destructive">Delete workspace</Button>,
    title: "Delete this workspace?",
    description: "Its connections, schemas and history are deleted permanently.",
    confirmLabel: "Delete workspace",
    destructive: true,
    onConfirm: () => new Promise((resolve) => setTimeout(resolve, 800)),
  },
} satisfies Meta<typeof ConfirmDialog>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Destructive: Story = {};
export const TypeToConfirm: Story = { args: { confirmationText: "Payments" } };
