import { Alert, Button, Checkbox, FormField, Input, Select } from "@dbmind/ui";
import { zodResolver } from "@hookform/resolvers/zod";
import { type FieldErrors, useForm, useWatch } from "react-hook-form";
import { applyServerErrors } from "@/shared/forms/server-errors";
import type { ConnectionInput } from "../api/connections";
import {
  type ConnectionFormInput,
  type ConnectionFormValues,
  connectionFormSchema,
  emptyMongo,
  emptyPostgres,
  toConnectionInput,
} from "../model/connection-form";
import { DATABASE_LABELS, ENVIRONMENT_LABELS, ENVIRONMENTS } from "../model/labels";

type ConnectionFormProps = {
  mode: "create" | "edit";
  defaultValues: ConnectionFormInput;
  submitLabel: string;
  onSubmit: (input: ConnectionInput) => Promise<unknown>;
  onCancel?: () => void;
};

type PostgresErrors = FieldErrors<Extract<ConnectionFormValues["settings"], { type: "POSTGRESQL" }>>;
type MongoErrors = FieldErrors<Extract<ConnectionFormValues["settings"], { type: "MONGODB" }>>;

const READ_ONLY_HINT = "Use an account that can only read. DBMind never writes to your database.";

export function ConnectionForm({
  mode,
  defaultValues,
  submitLabel,
  onSubmit,
  onCancel,
}: ConnectionFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    reset,
    getValues,
    control,
    formState: { errors, isSubmitting },
  } = useForm<ConnectionFormInput, unknown, ConnectionFormValues>({
    resolver: zodResolver(connectionFormSchema(mode)),
    defaultValues,
  });
  const type = useWatch({ control, name: "settings.type" });
  const keepSecretHint = mode === "edit" ? "Leave empty to keep the current one." : undefined;

  const submit = handleSubmit(async (values) => {
    try {
      await onSubmit(toConnectionInput(values));
    } catch (error) {
      applyServerErrors(error, setError, ["name", "environment", "tags"]);
    }
  });

  const postgresErrors = errors.settings as PostgresErrors | undefined;
  const mongoErrors = errors.settings as MongoErrors | undefined;

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="grid gap-5">
      {errors.root?.message && <Alert tone="danger" title={errors.root.message} />}

      {mode === "create" && (
        <fieldset className="grid gap-2">
          <legend className="mb-2 text-sm font-medium">Database</legend>
          <div className="grid grid-cols-2 gap-3">
            {(["POSTGRESQL", "MONGODB"] as const).map((option) => (
              <label
                key={option}
                className="flex cursor-pointer items-center gap-2 rounded-md border p-3 text-sm has-[:checked]:border-primary has-[:checked]:bg-primary-subtle"
              >
                <input
                  type="radio"
                  name="database-type"
                  value={option}
                  checked={type === option}
                  onChange={() => {
                    // Start the other database's fields from scratch; keep name, environment and tags.
                    reset({
                      ...getValues(),
                      settings: option === "POSTGRESQL" ? emptyPostgres() : emptyMongo(),
                    });
                  }}
                  className="accent-primary"
                />
                {DATABASE_LABELS[option]}
              </label>
            ))}
          </div>
        </fieldset>
      )}

      <div className="grid gap-4 sm:grid-cols-2">
        <FormField label="Name" error={errors.name?.message}>
          <Input autoComplete="off" placeholder="Production DB" {...register("name")} />
        </FormField>
        <FormField label="Environment" error={errors.environment?.message}>
          <Select {...register("environment")}>
            {ENVIRONMENTS.map((environment) => (
              <option key={environment} value={environment}>
                {ENVIRONMENT_LABELS[environment]}
              </option>
            ))}
          </Select>
        </FormField>
      </div>

      {type === "POSTGRESQL" ? (
        <div className="grid gap-4">
          <div className="grid gap-4 sm:grid-cols-[1fr_8rem]">
            <FormField label="Host" error={postgresErrors?.host?.message}>
              <Input autoComplete="off" placeholder="db.example.com" {...register("settings.host")} />
            </FormField>
            <FormField label="Port" error={postgresErrors?.port?.message}>
              <Input inputMode="numeric" {...register("settings.port")} />
            </FormField>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <FormField label="Database" error={postgresErrors?.databaseName?.message}>
              <Input autoComplete="off" {...register("settings.databaseName")} />
            </FormField>
            <FormField
              label="Username"
              description={READ_ONLY_HINT}
              error={postgresErrors?.username?.message}
            >
              <Input autoComplete="off" {...register("settings.username")} />
            </FormField>
          </div>
          <FormField label="Password" description={keepSecretHint} error={postgresErrors?.password?.message}>
            <Input type="password" autoComplete="new-password" {...register("settings.password")} />
          </FormField>
          <Checkbox
            label="Require TLS"
            description="Encrypts traffic and verifies the server certificate. Turn off only for local databases."
            {...register("settings.tls")}
          />
        </div>
      ) : (
        <div className="grid gap-4">
          <FormField
            label="Connection string"
            description={keepSecretHint ?? READ_ONLY_HINT}
            error={mongoErrors?.connectionString?.message}
          >
            <Input
              type="password"
              autoComplete="off"
              placeholder="mongodb+srv://reader:…@cluster0.example.mongodb.net"
              {...register("settings.connectionString")}
            />
          </FormField>
          <FormField label="Database" error={mongoErrors?.databaseName?.message}>
            <Input autoComplete="off" {...register("settings.databaseName")} />
          </FormField>
        </div>
      )}

      <FormField label="Tags" description="Optional, separated by commas." error={errors.tags?.message}>
        <Input autoComplete="off" placeholder="core, eu" {...register("tags")} />
      </FormField>

      <div className="flex gap-2">
        <Button type="submit" loading={isSubmitting}>
          {submitLabel}
        </Button>
        {onCancel && (
          <Button variant="ghost" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}
