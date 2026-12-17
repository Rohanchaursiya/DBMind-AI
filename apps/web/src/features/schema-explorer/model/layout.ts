import type { ELK } from "elkjs/lib/elk-api";
import type { GraphEdge, GraphNode } from "../api/schema";

export const NODE_WIDTH = 240;
const HEADER_HEIGHT = 44;
const ROW_HEIGHT = 22;
const MAX_ROWS = 6;

/** The height an entity node will have, so the layout leaves room for it. */
export function nodeHeight(node: GraphNode): number {
  const rows = Math.min(node.keyFields.length, MAX_ROWS) + (node.fieldCount > node.keyFields.length ? 1 : 0);
  return HEADER_HEIGHT + Math.max(rows, 1) * ROW_HEIGHT + 8;
}

export const MAX_KEY_ROWS = MAX_ROWS;

let elkInstance: Promise<ELK> | undefined;

/**
 * Layout of large schemas takes seconds, so ELK runs in a Web Worker and the page stays responsive.
 * Where workers do not exist (unit tests in jsdom), it runs in-thread instead.
 */
function elk(): Promise<ELK> {
  elkInstance ??=
    typeof Worker === "undefined"
      ? import("elkjs/lib/elk.bundled.js").then(({ default: Bundled }) => new Bundled())
      : import("elkjs/lib/elk-api").then(
          ({ default: ElkApi }) =>
            new ElkApi({
              workerFactory: () => new Worker(new URL("elkjs/lib/elk-worker.min.js", import.meta.url)),
            }),
        );
  return elkInstance;
}

/**
 * Positions entities left to right along their relationships (ELK "layered"), the usual reading
 * direction for ER diagrams. Entities without relationships are packed below.
 */
export async function layoutGraph(nodes: readonly GraphNode[], edges: readonly GraphEdge[]) {
  const result = await (
    await elk()
  ).layout({
    id: "root",
    layoutOptions: {
      "elk.algorithm": "layered",
      "elk.direction": "RIGHT",
      "elk.layered.spacing.nodeNodeBetweenLayers": "80",
      "elk.spacing.nodeNode": "40",
      "elk.separateConnectedComponents": "true",
      "elk.spacing.componentComponent": "60",
    },
    children: nodes.map((node) => ({ id: node.id, width: NODE_WIDTH, height: nodeHeight(node) })),
    edges: edges.map((edge) => ({ id: edge.id, sources: [edge.source], targets: [edge.target] })),
  });
  const positions = new Map<string, { x: number; y: number }>();
  for (const child of result.children ?? []) {
    positions.set(child.id, { x: child.x ?? 0, y: child.y ?? 0 });
  }
  return positions;
}
