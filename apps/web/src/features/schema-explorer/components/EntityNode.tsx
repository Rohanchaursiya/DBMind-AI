import { cn } from "@dbmind/ui";
import { Handle, type Node, type NodeProps, Position } from "@xyflow/react";
import { KeyRound, Link2 } from "lucide-react";
import type { GraphNode } from "../api/schema";
import { MAX_KEY_ROWS, NODE_WIDTH } from "../model/layout";
import { KIND_LABELS } from "../model/labels";

export type EntityNodeData = {
  entity: GraphNode;
  /** Fields of this entity that are part of a relationship. */
  relationshipFields: ReadonlySet<string>;
  primaryKey: ReadonlySet<string>;
  selected: boolean;
  dimmed: boolean;
};

export type EntityFlowNode = Node<EntityNodeData, "entity">;

/** One table or collection in the diagram: its name, kind and key fields. */
export function EntityNode({ data }: NodeProps<EntityFlowNode>) {
  const { entity, relationshipFields, primaryKey, selected, dimmed } = data;
  const shown = entity.keyFields.slice(0, MAX_KEY_ROWS);
  const hidden = entity.fieldCount - shown.length;
  return (
    <div
      style={{ width: NODE_WIDTH }}
      className={cn(
        "rounded-md border bg-surface text-xs shadow-sm transition-opacity",
        selected && "border-primary ring-2 ring-primary/30",
        dimmed && "opacity-35",
      )}
      data-testid={`entity-node-${entity.name}`}
    >
      <Handle type="target" position={Position.Left} className="!bg-muted-foreground" />
      <div className="flex items-baseline justify-between gap-2 border-b px-3 py-2">
        <span className="truncate text-sm font-semibold" title={`${entity.schema}.${entity.name}`}>
          {entity.name}
        </span>
        <span className="shrink-0 text-muted-foreground">{KIND_LABELS[entity.kind]}</span>
      </div>
      <ul className="px-3 py-1">
        {shown.map((field) => (
          <li key={field} className="flex h-[22px] items-center gap-1.5 truncate font-mono">
            {primaryKey.has(field) ? (
              <KeyRound aria-label="Primary key" className="size-3 shrink-0 text-warning" />
            ) : relationshipFields.has(field) ? (
              <Link2 aria-label="Relationship" className="size-3 shrink-0 text-info" />
            ) : null}
            {field}
          </li>
        ))}
        {hidden > 0 && (
          <li className="flex h-[22px] items-center text-muted-foreground">+{hidden} more fields</li>
        )}
      </ul>
      <Handle type="source" position={Position.Right} className="!bg-muted-foreground" />
    </div>
  );
}
