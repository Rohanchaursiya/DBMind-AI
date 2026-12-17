import { Skeleton } from "@dbmind/ui";

export type VersionLabelProps =
  { status: "pending" } | { status: "error" } | { status: "success"; version: string };

/** Presentational: renders whatever state it is given. No data fetching here. */
export function VersionLabel(props: VersionLabelProps) {
  switch (props.status) {
    case "pending":
      return <Skeleton className="h-4 w-20" />;
    case "error":
      return <span>API unavailable</span>;
    case "success":
      return <span>API {props.version}</span>;
  }
}
