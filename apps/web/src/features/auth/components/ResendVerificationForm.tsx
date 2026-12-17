import { Alert, Button, FormField, Input } from "@dbmind/ui";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { applyServerErrors } from "@/shared/forms/server-errors";
import { type ResendValues, resendSchema } from "../model/schemas";

type ResendVerificationFormProps = {
  defaultEmail?: string | undefined;
  onSubmit: (email: string) => Promise<unknown>;
};

export function ResendVerificationForm({ defaultEmail = "", onSubmit }: ResendVerificationFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting, isSubmitSuccessful },
  } = useForm<ResendValues>({ resolver: zodResolver(resendSchema), defaultValues: { email: defaultEmail } });

  const submit = handleSubmit(async ({ email }) => {
    try {
      await onSubmit(email);
    } catch (error) {
      applyServerErrors(error, setError, ["email"]);
    }
  });

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="grid gap-3">
      {isSubmitSuccessful && (
        <Alert tone="success" title="If that account needs confirming, a new link is on its way." />
      )}
      {errors.root?.message && <Alert tone="danger" title={errors.root.message} />}
      <FormField label="Email" error={errors.email?.message}>
        <Input type="email" autoComplete="email" {...register("email")} />
      </FormField>
      <Button type="submit" variant="outline" loading={isSubmitting}>
        Send a new link
      </Button>
    </form>
  );
}
