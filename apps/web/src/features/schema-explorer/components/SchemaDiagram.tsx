import { formatPercent } from "@/shared/lib/format";
import { Skeleton } from "@dbmind/ui";
import {
  Background,
  Controls,
  type Edge,
  MarkerType,
  MiniMap,
  ReactFlow,
  ReactFlowProvider,
} from "@xyflow/react";
import { type ReactNode, useEffect, useMemo, useState } from "react";
import type { SchemaGraph } from "../api/schema";
import { layoutGraph } from "../model/layout";
import { type EntityFlowNode, EntityNode } from "./EntityNode";

const nodeTypes = { entity: EntityNode };

type SchemaDiagramProps = {
  graph: SchemaGraph;
  selectedId?: string | undefined;
  onSelect: (entityId: string | undefined) => void;
  /** Rendered over the diagram, top right (e.g. the export menu). Has access to the flow instance. */
  toolbar?: ReactNode;
};

/**
 * The ER diagram. Confirmed relationships (declared foreign keys) are solid; inferred ones (guessed
 * from data) are dashed and show their confidence, so the two can never be mistaken for each other.
 * Selecting an entity highlights it and its direct neighbours.
 */
export function SchemaDiagram(props: SchemaDiagramProps) {
  return (
    <ReactFlowProvider>
      <Diagram {...props} />
    </ReactFlowProvider>
  );
}

/** Entities from which the diagram no longer fits comfortably and a minimap helps. */
const MINIMAP_FROM = 12;

function Diagram({ graph, selectedId, onSelect, toolbar }: SchemaDiagramProps) {
  const [positions, setPositions] = useState<Map<string, { x: number; y: number }>>();

  useEffect(() => {
    let current = true;
    void layoutGraph(graph.nodes, graph.edges).then((result) => {
      if (current) setPositions(result);
    });
    return () => {
      current = false;
    };
  }, [graph]);

  const neighbours = useMemo(() => {
    const ids = new Set<string>();
    if (selectedId) {
      ids.add(selectedId);
      for (const edge of graph.edges) {
        if (edge.source === selectedId) ids.add(edge.target);
        if (edge.target === selectedId) ids.add(edge.source);
      }
    }
    return ids;
  }, [graph.edges, selectedId]);

  const nodes = useMemo<EntityFlowNode[]>(() => {
    if (!positions) return [];
    const relationshipFields = new Map<string, Set<string>>();
    for (const edge of graph.edges) {
      const fields = relationshipFields.get(edge.source) ?? new Set<string>();
      edge.sourceFields.forEach((field) => fields.add(field));
      relationshipFields.set(edge.source, fields);
    }
    return graph.nodes.map((entity) => {
      const relationship = relationshipFields.get(entity.id) ?? new Set<string>();
      return {
        id: entity.id,
        type: "entity",
        position: positions.get(entity.id) ?? { x: 0, y: 0 },
        data: {
          entity,
          relationshipFields: relationship,
          primaryKey: new Set(entity.keyFields.filter((field) => !relationship.has(field))),
          selected: entity.id === selectedId,
          dimmed: selectedId !== undefined && !neighbours.has(entity.id),
        },
      };
    });
  }, [graph, positions, selectedId, neighbours]);

  const edges = useMemo<Edge[]>(
    () =>
      graph.edges.map((edge) => {
        const inferred = edge.origin === "INFERRED";
        const highlighted =
          selectedId !== undefined && (edge.source === selectedId || edge.target === selectedId);
        const label = inferred
          ? `inferred${edge.confidence === undefined ? "" : ` · ${formatPercent(edge.confidence)}`}`
          : undefined;
        return {
          id: edge.id,
          source: edge.source,
          target: edge.target,
          type: "smoothstep",
          ...(label ? { label } : {}),
          ariaLabel: `${edge.sourceFields.join(", ")} ${inferred ? "probably refers to" : "references"} ${edge.targetFields.join(", ")}`,
          markerEnd: { type: MarkerType.ArrowClosed },
          style: {
            strokeWidth: highlighted ? 2 : 1.25,
            strokeDasharray: inferred ? "6 4" : undefined,
            opacity: selectedId !== undefined && !highlighted ? 0.25 : 1,
          },
          className: inferred ? "edge-inferred" : "edge-confirmed",
        };
      }),
    [graph.edges, selectedId],
  );

  if (!positions) {
    return <Skeleton className="size-full" />;
  }
  return (
    <div className="relative size-full" data-testid="schema-diagram">
      <ReactFlow
        nodes={nodes}
        edges={edges}
        nodeTypes={nodeTypes}
        fitView
        minZoom={0.1}
        nodesConnectable={false}
        onNodeClick={(_, node) => {
          onSelect(node.id);
        }}
        onPaneClick={() => {
          onSelect(undefined);
        }}
        proOptions={{ hideAttribution: true }}
      >
        <Background gap={24} />
        <Controls showInteractive={false} />
        {/* A small diagram fits on screen; the minimap would only cover it. */}
        {graph.nodes.length >= MINIMAP_FROM && (
          <MiniMap pannable zoomable style={{ width: 160, height: 110 }} className="hidden xl:block" />
        )}
      </ReactFlow>
      {toolbar && <div className="absolute top-3 right-3 z-10">{toolbar}</div>}
    </div>
  );
}
