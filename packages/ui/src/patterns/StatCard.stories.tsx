import type { Meta, StoryObj } from "@storybook/react-vite";
import { Database, Gauge, Plug } from "lucide-react";
import { StatCard } from "./StatCard";

const meta = {
  title: "Patterns/StatCard",
  component: StatCard,
} satisfies Meta<typeof StatCard>;

export default meta;
type Story = StoryObj<typeof meta>;

export const States: Story = {
  args: { label: "Database size" },
  render: () => (
    <div className="grid max-w-3xl grid-cols-3 gap-4">
      <StatCard label="Database size" icon={Database} value="1.2 GB" hint="Including indexes" />
      <StatCard label="Connections" icon={Plug} hint="Grant the clusterMonitor role to read server status." />
      <StatCard
        label="Cache hit ratio"
        icon={Gauge}
        missingLabel="Not supported"
        hint="Measured for the WiredTiger storage engine only."
      />
    </div>
  ),
};
