import { Alert, Button, Card, CardContent, CardDescription, CardHeader, CardTitle } from "@dbmind/ui";
import { formatRelativeTime } from "@/shared/lib/format";
import type { Connection } from "../api/connections";
import { CapabilityList } from "./CapabilityList";

type LastTestCardProps = {
  connection: Connection;
  testing: boolean;
  onTest: () => void;
};

/** The saved connection's latest test, and a way to run it again. */
export function LastTestCard({ connection, testing, onTest }: LastTestCardProps) {
  const { status, lastCheckedAt, serverVersion, capabilities, lastError } = connection;
  return (
    <Card>
      <CardHeader className="flex-row items-start justify-between">
        <div className="grid gap-1.5">
          <CardTitle>Connection test</CardTitle>
          <CardDescription>
            {lastCheckedAt ? `Last tested ${formatRelativeTime(lastCheckedAt)}.` : "Not tested yet."}
          </CardDescription>
        </div>
        <Button variant="outline" size="sm" loading={testing} onClick={onTest}>
          Test now
        </Button>
      </CardHeader>
      <CardContent className="grid gap-3">
        {status === "CONNECTED" && (
          <>
            <p className="text-sm">
              Connected{serverVersion ? ` to version ${serverVersion}` : ""}. DBMind can:
            </p>
            <CapabilityList capabilities={capabilities} />
          </>
        )}
        {status === "FAILED" && (
          <Alert tone="danger" title="The last test failed">
            {lastError}
          </Alert>
        )}
        {status === "PENDING" && (
          <p className="text-sm text-muted-foreground">Test the connection to see what DBMind can read.</p>
        )}
      </CardContent>
    </Card>
  );
}
