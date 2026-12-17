import { Alert } from "@dbmind/ui";
import type { ConnectionTestResult } from "../api/connections";
import { CapabilityList } from "./CapabilityList";

/** The outcome of a test: what works, what to fix, or why it failed. */
export function ConnectionTestResultPanel({ result }: { result: ConnectionTestResult }) {
  if (!result.ok) {
    return (
      <Alert tone="danger" title="Could not connect">
        {result.error}
      </Alert>
    );
  }
  return (
    <div className="grid gap-3">
      <Alert
        tone="success"
        title={`Connected${result.serverVersion ? ` to version ${result.serverVersion}` : ""}`}
      >
        Answered in {result.durationMs} ms.
      </Alert>
      <CapabilityList capabilities={result.capabilities} />
      {result.warnings.map((warning) => (
        <Alert key={warning} tone="warning" title={warning} />
      ))}
    </div>
  );
}
