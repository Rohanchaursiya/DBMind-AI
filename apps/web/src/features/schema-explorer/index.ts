import { lazy } from "react";

// Public API of the schema explorer feature. The page is loaded on demand: React Flow and ELK
// are large, and only this page needs them.
export const SchemaExplorerPage = lazy(() =>
  import("./pages/SchemaExplorerPage").then((module) => ({ default: module.SchemaExplorerPage })),
);

// Hooks other features may compose (small: they do not pull in the diagram).
export { useSchemaSummary } from "./api/schema";
export { useSchemaEntities } from "./api/schema";
export type { EntityKind } from "./api/schema";
