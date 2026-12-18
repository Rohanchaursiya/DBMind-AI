import { Button, cn, Input, Select, Skeleton } from "@dbmind/ui";
import { Search } from "lucide-react";
import type { EntityKind, EntitySummary } from "../api/schema";
import { KIND_LABELS, KINDS } from "../model/labels";

type EntityListProps = {
  entities: readonly EntitySummary[] | undefined;
  search: string;
  kind: EntityKind | undefined;
  selectedId?: string | undefined;
  hasMore: boolean;
  loadingMore: boolean;
  onSearchChange: (search: string) => void;
  onKindChange: (kind: EntityKind | undefined) => void;
  onSelect: (entityId: string) => void;
  onLoadMore: () => void;
};

/** Presentational: the searchable, filterable list of entities beside the diagram. */
export function EntityList(props: EntityListProps) {
  const { entities, search, kind, selectedId, hasMore, loadingMore } = props;
  return (
    <div className="flex min-h-0 flex-col gap-3">
      <div className="relative">
        <Search
          aria-hidden
          className="absolute top-1/2 left-2.5 size-4 -translate-y-1/2 text-muted-foreground"
        />
        <Input
          type="search"
          aria-label="Search entities"
          placeholder="Search tables and collections"
          className="pl-8"
          value={search}
          onChange={(event) => {
            props.onSearchChange(event.target.value);
          }}
        />
      </div>
      <Select
        aria-label="Kind"
        value={kind ?? ""}
        onChange={(event) => {
          props.onKindChange(event.target.value === "" ? undefined : (event.target.value as EntityKind));
        }}
      >
        <option value="">All kinds</option>
        {KINDS.map((value) => (
          <option key={value} value={value}>
            {KIND_LABELS[value]}
          </option>
        ))}
      </Select>
      <div className="min-h-0 flex-1 overflow-y-auto rounded-md border bg-surface">
        {!entities && <Skeleton className="m-2 h-24" />}
        {entities?.length === 0 && <p className="p-3 text-sm text-muted-foreground">Nothing matches.</p>}
        <ul aria-label="Entities">
          {entities?.map((entity) => (
            <li key={entity.id}>
              <button
                type="button"
                aria-current={entity.id === selectedId ? "true" : undefined}
                className={cn(
                  "flex w-full flex-col items-start px-3 py-1.5 text-left text-sm hover:bg-muted",
                  "aria-[current=true]:bg-primary-subtle aria-[current=true]:text-primary",
                )}
                onClick={() => {
                  props.onSelect(entity.id);
                }}
              >
                <span className="w-full truncate font-medium">{entity.name}</span>
                <span className="text-xs text-muted-foreground">
                  {entity.schema} · {KIND_LABELS[entity.kind]}
                </span>
              </button>
            </li>
          ))}
        </ul>
        {hasMore && (
          <div className="p-2">
            <Button
              variant="ghost"
              size="sm"
              className="w-full"
              loading={loadingMore}
              onClick={props.onLoadMore}
            >
              Load more
            </Button>
          </div>
        )}
      </div>
    </div>
  );
}
