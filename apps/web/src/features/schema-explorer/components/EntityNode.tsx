import { cn } from "@dbmind/ui";
import { Handle, type Node, type NodeProps, Position } from "@xyflow/react";
import { KeyRound, Link2 } from "lucide-react";
import type { GraphNode } from "../api/schema";
import { MAX_KEY_ROWS, NODE_WIDTH } from "../model/layout";
import { KIND_STYLES } from "../model/kinds";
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
        "overflow-hidden rounded-xl border bg-surface text-xs shadow-md transition-[opacity,box-shadow]",
        selected && "border-primary shadow-glow ring-2 ring-primary/30",
        dimmed && "opacity-35",
      )}
      data-testid={`entity-node-${entity.name}`}
    >
      <Handle type="target" position={Position.Left} className="!bg-muted-foreground" />
      <div
        className={cn(
          "flex items-center justify-between gap-2 border-b px-3 py-2",
          KIND_STYLES[entity.kind].band,
        )}
      >
        <span className="flex min-w-0 items-center gap-1.5">
          <KindGlyph kind={entity.kind} />
          <span
            className="truncate font-mono text-sm font-semibold"
            title={`${entity.schema}.${entity.name}`}
          >
            {entity.name}
          </span>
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

function KindGlyph({ kind }: { kind: GraphNode["kind"] }) {
  const { icon: Icon, text } = KIND_STYLES[kind];
  return <Icon aria-hidden className={cn("size-3.5 shrink-0", text)} />;
}
