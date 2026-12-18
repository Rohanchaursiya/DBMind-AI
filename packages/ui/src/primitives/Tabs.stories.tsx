import type { Meta, StoryObj } from "@storybook/react-vite";
import { History, Network } from "lucide-react";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "./Tabs";

const meta = {
  title: "Primitives/Tabs",
  component: Tabs,
} satisfies Meta<typeof Tabs>;

export default meta;
type Story = StoryObj<typeof meta>;

export const WithIcons: Story = {
  render: () => (
    <Tabs defaultValue="diagram" className="grid gap-3">
      <TabsList aria-label="Schema views">
        <TabsTrigger value="diagram">
          <Network aria-hidden /> Diagram
        </TabsTrigger>
        <TabsTrigger value="changes">
          <History aria-hidden /> Changes
        </TabsTrigger>
      </TabsList>
      <TabsContent value="diagram" className="text-sm">
        The entity-relationship diagram.
      </TabsContent>
      <TabsContent value="changes" className="text-sm">
        What changed between discoveries.
      </TabsContent>
    </Tabs>
  ),
};
