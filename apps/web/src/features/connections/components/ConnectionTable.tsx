import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@dbmind/ui";
import type { ReactNode } from "react";
import { formatRelativeTime } from "@/shared/lib/format";
import type { Connection } from "../api/connections";
import { DATABASE_LABELS } from "../model/labels";
import { ConnectionStatusBadge, EnvironmentBadge } from "./ConnectionBadges";
import { EngineMark } from "./EngineMark";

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
          <TableHead>Host</TableHead>
          <TableHead>Environment</TableHead>
          <TableHead>Status</TableHead>
          <TableHead className="text-right">Last tested</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {connections.map((connection) => (
          <TableRow key={connection.id}>
            <TableCell>
              <div className="flex items-center gap-3">
                <EngineMark type={connection.type} />
                <div className="grid min-w-0">
                  <span className="truncate font-medium">{renderName(connection)}</span>
                  <span className="truncate text-xs text-muted-foreground">
                    {DATABASE_LABELS[connection.type]} ·{" "}
                    <span className="font-mono">{connection.endpoint.databaseName}</span>
                  </span>
                </div>
              </div>
            </TableCell>
            <TableCell className="max-w-56 truncate font-mono text-xs text-muted-foreground">
              {connection.endpoint.hosts}
            </TableCell>
            <TableCell>
              <EnvironmentBadge environment={connection.environment} />
            </TableCell>
            <TableCell>
              <ConnectionStatusBadge status={connection.status} />
            </TableCell>
            <TableCell className="text-right text-xs text-muted-foreground">
              {connection.lastCheckedAt ? formatRelativeTime(connection.lastCheckedAt) : "Never"}
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}
