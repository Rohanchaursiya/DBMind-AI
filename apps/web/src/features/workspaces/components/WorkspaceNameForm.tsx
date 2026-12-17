import { Alert, Button, FormField, Input } from "@dbmind/ui";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { applyServerErrors } from "@/shared/forms/server-errors";
import { type WorkspaceNameValues, workspaceNameSchema } from "../model/schemas";

type WorkspaceNameFormProps = {
  submitLabel: string;
  defaultName?: string;
  description?: string;
  onSubmit: (name: string) => Promise<unknown>;
};

/** Used to create a workspace and to rename one. */
export function WorkspaceNameForm({
  submitLabel,
  defaultName = "",
  description,
  onSubmit,
}: WorkspaceNameFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<WorkspaceNameValues>({
    resolver: zodResolver(workspaceNameSchema),
    defaultValues: { name: defaultName },
  });

  const submit = handleSubmit(async ({ name }) => {
    try {
      await onSubmit(name);
    } catch (error) {
      applyServerErrors(error, setError, ["name"]);
    }
  });

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="grid gap-4">
      {errors.root?.message && <Alert tone="danger" title={errors.root.message} />}
      <FormField label="Workspace name" description={description} error={errors.name?.message}>
        <Input autoComplete="off" {...register("name")} />
      </FormField>
      <div>
        <Button type="submit" loading={isSubmitting} disabled={defaultName !== "" && !isDirty}>
          {submitLabel}
        </Button>
      </div>
    </form>
  );
}
