import { formatBytes, formatPercent } from "@/shared/lib/format";
import { Badge, Button } from "@dbmind/ui";
import { KeyRound, X } from "lucide-react";
import type { EntityDetail, FieldInfo, RelationshipInfo } from "../api/schema";
import { formatRowEstimate, KIND_LABELS } from "../model/labels";

type EntityDetailsProps = {
  entity: EntityDetail;
  onSelect: (entityId: string) => void;
  onClose: () => void;
};

/** Presentational: everything discovered about one entity. */
export function EntityDetails({ entity, onSelect, onClose }: EntityDetailsProps) {
  const sampled = entity.fields.some((field) => field.frequency !== undefined);
  const facts = [
    KIND_LABELS[entity.kind],
    formatRowEstimate(entity.estimatedRows, entity.kind),
    formatBytes(entity.sizeBytes),
  ].filter(Boolean);
  return (
    <section aria-label={`Details of ${entity.name}`} className="grid gap-5 text-sm">
      <header className="flex items-start justify-between gap-2">
        <div className="grid gap-1">
          <p className="text-xs text-muted-foreground">{entity.schema}</p>
          <h2 className="text-lg font-semibold break-all">{entity.name}</h2>
          <p className="text-xs text-muted-foreground">{facts.join(" · ")}</p>
          {entity.comment && <p className="text-muted-foreground">{entity.comment}</p>}
        </div>
        <Button variant="ghost" size="icon" aria-label="Close details" onClick={onClose}>
          <X aria-hidden />
        </Button>
      </header>

      <div className="grid gap-2">
        <h3 className="font-medium">
          Fields <span className="text-muted-foreground">({entity.fields.length})</span>
        </h3>
        {sampled && (
          <p className="text-xs text-muted-foreground">
            Inferred from a sample of documents; percentages show how often each field appears.
          </p>
        )}
        <ul className="grid divide-y rounded-md border">
          {entity.fields.map((field) => (
            <FieldRow key={field.name} field={field} />
          ))}
        </ul>
      </div>

      {entity.indexes.length > 0 && (
        <div className="grid gap-2">
          <h3 className="font-medium">Indexes</h3>
          <ul className="grid gap-1">
            {entity.indexes.map((index) => (
              <li key={index.name} className="flex flex-wrap items-center gap-1.5">
                <span className="font-mono text-xs">{index.name}</span>
                {index.primary ? (
                  <Badge tone="warning">primary</Badge>
                ) : (
                  index.unique && <Badge>unique</Badge>
                )}
                <span className="text-xs text-muted-foreground">
                  {index.fields.length > 0 ? `(${index.fields.join(", ")})` : "expression"}
                </span>
              </li>
            ))}
          </ul>
        </div>
      )}

      <Relations title="References" relations={entity.references} direction="to" onSelect={onSelect} />
      <Relations title="Referenced by" relations={entity.referencedBy} direction="from" onSelect={onSelect} />
    </section>
  );
}

function FieldRow({ field }: { field: FieldInfo }) {
  const mixed = field.observedTypes.length > 1;
  return (
    <li className="grid gap-0.5 px-3 py-1.5">
      <div className="flex items-center justify-between gap-2">
        <span className="flex min-w-0 items-center gap-1.5 font-mono text-xs">
          {field.primaryKey && <KeyRound aria-label="Primary key" className="size-3 shrink-0 text-warning" />}
          <span className="truncate" title={field.name}>
            {field.name}
          </span>
        </span>
        <span className="shrink-0 font-mono text-xs text-muted-foreground">
          {field.dataType}
          {!field.nullable && <span title="Required"> · not null</span>}
        </span>
      </div>
      {(mixed || field.frequency !== undefined || field.comment) && (
        <div className="flex flex-wrap items-center gap-1.5 text-xs text-muted-foreground">
          {field.frequency !== undefined && <span>in {formatPercent(field.frequency)} of documents</span>}
          {mixed && <Badge tone="warning">mixed types: {field.observedTypes.join(", ")}</Badge>}
          {field.comment && <span>{field.comment}</span>}
        </div>
      )}
    </li>
  );
}

type RelationsProps = {
  title: string;
  relations: readonly RelationshipInfo[];
  direction: "to" | "from";
  onSelect: (entityId: string) => void;
};

function Relations({ title, relations, direction, onSelect }: RelationsProps) {
  if (relations.length === 0) return null;
  return (
    <div className="grid gap-2">
      <h3 className="font-medium">{title}</h3>
      <ul className="grid gap-1.5">
        {relations.map((relation) => (
          <li key={relation.id} className="flex flex-wrap items-center gap-1.5">
            <span className="font-mono text-xs">{relation.fromFields.join(", ")}</span>
            <span aria-hidden className="text-muted-foreground">
              {direction === "to" ? "→" : "←"}
            </span>
            <button
              type="button"
              className="font-medium text-primary hover:underline"
              onClick={() => {
                onSelect(relation.other.id);
              }}
            >
              {relation.other.name}
            </button>
            <span className="font-mono text-xs text-muted-foreground">
              ({relation.otherFields.join(", ")})
            </span>
            {relation.origin === "INFERRED" ? (
              <Badge tone="info">
                inferred{relation.confidence === undefined ? "" : ` · ${formatPercent(relation.confidence)}`}
              </Badge>
            ) : (
              <Badge tone="success">foreign key</Badge>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
