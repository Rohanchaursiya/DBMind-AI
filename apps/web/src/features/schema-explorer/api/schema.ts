import type { Schemas } from "@dbmind/api-client";
import { infiniteQueryOptions, queryOptions, useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { api, unwrap } from "@/shared/api/client";

export type SchemaGraph = Schemas["SchemaGraph"];
export type GraphNode = Schemas["GraphNode"];
export type GraphEdge = Schemas["GraphEdge"];
export type EntityKind = Schemas["EntityKind"];
export type EntitySummary = Schemas["SchemaEntitySummary"];
export type EntityDetail = Schemas["SchemaEntityDetail"];
export type FieldInfo = Schemas["SchemaFieldInfo"];
export type RelationshipInfo = Schemas["SchemaRelationshipInfo"];
export type SchemaChange = Schemas["SchemaChangeInfo"];

type Scope = { workspaceId: string; connectionId: string };

const path = ({ workspaceId, connectionId }: Scope) => ({ workspaceId, connectionId });

export const schemaKeys = {
  all: (scope: Scope) =>
    ["workspaces", scope.workspaceId, "connections", scope.connectionId, "schema"] as const,
  summary: (scope: Scope) => [...schemaKeys.all(scope), "summary"] as const,
  graph: (scope: Scope) => [...schemaKeys.all(scope), "graph"] as const,
  entities: (scope: Scope, search: string, kind?: EntityKind) =>
    [...schemaKeys.all(scope), "entities", { search, kind }] as const,
  entity: (scope: Scope, entityId: string) => [...schemaKeys.all(scope), "entity", entityId] as const,
  changes: (scope: Scope, from?: string) => [...schemaKeys.all(scope), "changes", { from }] as const,
};

export const schemaSummaryQueryOptions = (scope: Scope) =>
  queryOptions({
    queryKey: schemaKeys.summary(scope),
    queryFn: () =>
      unwrap(
        api.GET("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/schema", {
          params: { path: path(scope) },
        }),
      ),
  });

export function useSchemaSummary(scope: Scope, enabled = true) {
  return useQuery({ ...schemaSummaryQueryOptions(scope), enabled });
}

export function useSchemaGraph(scope: Scope, enabled: boolean) {
  return useQuery({
    queryKey: schemaKeys.graph(scope),
    queryFn: () =>
      unwrap(
        api.GET("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/schema/graph", {
          params: { path: path(scope) },
        }),
      ),
    enabled,
    staleTime: 5 * 60_000,
  });
}

export function useSchemaEntities(scope: Scope, search: string, kind?: EntityKind, enabled = true) {
  return useInfiniteQuery(
    infiniteQueryOptions({
      queryKey: schemaKeys.entities(scope, search, kind),
      queryFn: ({ pageParam }) =>
        unwrap(
          api.GET("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/schema/entities", {
            params: {
              path: path(scope),
              query: {
                limit: 50,
                ...(search ? { search } : {}),
                ...(kind ? { kind } : {}),
                ...(pageParam ? { cursor: pageParam } : {}),
              },
            },
          }),
        ),
      initialPageParam: undefined as string | undefined,
      getNextPageParam: (page) => page.nextCursor,
      enabled,
    }),
  );
}

export function useSchemaEntity(scope: Scope, entityId: string) {
  return useQuery({
    queryKey: schemaKeys.entity(scope, entityId),
    queryFn: () =>
      unwrap(
        api.GET("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/schema/entities/{entityId}", {
          params: { path: { ...path(scope), entityId } },
        }),
      ),
    staleTime: 5 * 60_000,
  });
}

export function useSchemaChanges(scope: Scope, from?: string) {
  return useInfiniteQuery(
    infiniteQueryOptions({
      queryKey: schemaKeys.changes(scope, from),
      queryFn: ({ pageParam }) =>
        unwrap(
          api.GET("/api/v1/workspaces/{workspaceId}/connections/{connectionId}/schema/changes", {
            params: {
              path: path(scope),
              query: { limit: 100, ...(from ? { from } : {}), ...(pageParam ? { cursor: pageParam } : {}) },
            },
          }),
        ),
      initialPageParam: undefined as string | undefined,
      getNextPageParam: (page) => page.nextCursor,
    }),
  );
}
