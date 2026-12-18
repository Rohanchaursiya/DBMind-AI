import { Boxes, Eye, FileJson, Globe, Layers, type LucideIcon, Table2 } from "lucide-react";
import type { EntityKind } from "../api/schema";

/** How each kind of entity looks, in the list and on the diagram: an icon and a tint. */
export const KIND_STYLES: Record<EntityKind, { icon: LucideIcon; text: string; tone: string; band: string }> =
  {
    TABLE: { icon: Table2, text: "text-info", tone: "bg-info/12 text-info", band: "bg-info/8" },
    PARTITIONED_TABLE: { icon: Layers, text: "text-info", tone: "bg-info/12 text-info", band: "bg-info/8" },
    VIEW: { icon: Eye, text: "text-accent", tone: "bg-accent/12 text-accent", band: "bg-accent/8" },
    MATERIALIZED_VIEW: {
      icon: Boxes,
      text: "text-accent",
      tone: "bg-accent/12 text-accent",
      band: "bg-accent/8",
    },
    FOREIGN_TABLE: {
      icon: Globe,
      text: "text-warning",
      tone: "bg-warning/12 text-warning",
      band: "bg-warning/8",
    },
    COLLECTION: {
      icon: FileJson,
      text: "text-success",
      tone: "bg-success/12 text-success",
      band: "bg-success/8",
    },
  };
