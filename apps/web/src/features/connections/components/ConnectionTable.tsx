import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@dbmind/ui";
import type { ReactNode } from "react";
import type { Connection } from "../api/connections";
import { DATABASE_LABELS } from "../model/labels";
import { ConnectionStatusBadge, EnvironmentBadge } from "./ConnectionBadges";

type ConnectionTableProps = {
  connections: readonly Connection[];
  /** Renders the name cell, usually as a link to the connection. */
  renderName: (connection: Connection) => ReactNode;
};

export function ConnectionTable({ connections, renderName }: ConnectionTableProps) {
  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead>Name</TableHead>
          <TableHead>Database</TableHead>
          <TableHead>Host</TableHead>
          <TableHead>Environment</TableHead>
          <TableHead>Status</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {connections.map((connection) => (
          <TableRow key={connection.id}>
            <TableCell className="font-medium">{renderName(connection)}</TableCell>
            <TableCell>
              {DATABASE_LABELS[connection.type]}
              <span className="block text-xs text-muted-foreground">{connection.endpoint.databaseName}</span>
            </TableCell>
            <TableCell className="max-w-56 truncate font-mono text-xs">{connection.endpoint.hosts}</TableCell>
            <TableCell>
              <EnvironmentBadge environment={connection.environment} />
            </TableCell>
            <TableCell>
              <ConnectionStatusBadge status={connection.status} />
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}
