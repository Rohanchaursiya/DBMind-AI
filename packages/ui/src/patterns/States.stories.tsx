import type { Meta, StoryObj } from "@storybook/react-vite";
import { Database } from "lucide-react";
import { Button } from "../primitives/Button";
import { EmptyState } from "./EmptyState";
import { ErrorState } from "./ErrorState";

const meta = {
  title: "Patterns/States",
} satisfies Meta;

export default meta;
type Story = StoryObj<typeof meta>;

export const Empty: Story = {
  render: () => (
    <EmptyState
      icon={Database}
      title="No databases connected"
      description="Connect PostgreSQL or MongoDB with a read-only account to get started."
      action={<Button>Add connection</Button>}
    />
  ),
};

export const Error: Story = {
  render: () => <ErrorState description="We could not load your connections." onRetry={() => undefined} />,
};
