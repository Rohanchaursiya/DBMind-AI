import type { Meta, StoryObj } from "@storybook/react-vite";
import { Input } from "../primitives/Input";
import { FormField } from "./FormField";

const meta = {
  title: "Patterns/FormField",
  component: FormField,
  args: { label: "Host", children: <Input placeholder="db.example.com" /> },
  decorators: [(Story) => <div className="max-w-sm">{Story()}</div>],
} satisfies Meta<typeof FormField>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Default: Story = {};

export const WithDescription: Story = {
  args: { description: "Use a read-only account. DBMind never writes to your database." },
};

export const WithError: Story = {
  args: { error: "Host is required." },
};
