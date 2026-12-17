import { useMeta } from "../api/queries";
import { VersionLabel } from "./VersionLabel";

/** Container: connects the meta query to the presentational label. */
export function ApiVersion() {
  const meta = useMeta();

  if (meta.isPending) {
    return <VersionLabel status="pending" />;
  }
  if (meta.isError) {
    return <VersionLabel status="error" />;
  }
  return <VersionLabel status="success" version={meta.data.version} />;
}
