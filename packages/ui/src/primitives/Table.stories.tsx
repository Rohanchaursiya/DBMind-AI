import type { Meta, StoryObj } from "@storybook/react-vite";
import { Badge } from "./Badge";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "./Table";

const meta = { title: "Primitives/Table" } satisfies Meta;

export default meta;
type Story = StoryObj<typeof meta>;

export const Connections: Story = {
  render: () => (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead>Name</TableHead>
          <TableHead>Environment</TableHead>
          <TableHead>Status</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        <TableRow>
          <TableCell className="font-medium">Production DB</TableCell>
          <TableCell>Production</TableCell>
          <TableCell>
            <Badge tone="success">Connected</Badge>
          </TableCell>
        </TableRow>
        <TableRow>
          <TableCell className="font-medium">Events</TableCell>
          <TableCell>Staging</TableCell>
          <TableCell>
            <Badge>Not tested yet</Badge>
          </TableCell>
        </TableRow>
      </TableBody>
    </Table>
  ),
};
