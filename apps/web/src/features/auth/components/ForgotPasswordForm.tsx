import { Alert, Button, FormField, Input } from "@dbmind/ui";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { applyServerErrors } from "@/shared/forms/server-errors";
import { type ForgotPasswordValues, forgotPasswordSchema } from "../model/schemas";

type ForgotPasswordFormProps = {
  onSubmit: (email: string) => Promise<unknown>;
};

export function ForgotPasswordForm({ onSubmit }: ForgotPasswordFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    getValues,
    formState: { errors, isSubmitting, isSubmitSuccessful },
  } = useForm<ForgotPasswordValues>({
    resolver: zodResolver(forgotPasswordSchema),
    defaultValues: { email: "" },
  });

  const submit = handleSubmit(async ({ email }) => {
    try {
      await onSubmit(email);
    } catch (error) {
      applyServerErrors(error, setError, ["email"]);
    }
  });

  if (isSubmitSuccessful) {
    // Same message whether or not the account exists.
    return (
      <Alert tone="success" title="Check your email">
        If an account exists for {getValues("email")}, we sent a link to reset its password. It expires in 1
        hour.
      </Alert>
    );
  }

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="grid gap-4">
      {errors.root?.message && <Alert tone="danger" title={errors.root.message} />}
      <FormField label="Email" error={errors.email?.message}>
        <Input type="email" autoComplete="email" {...register("email")} />
      </FormField>
      <Button type="submit" loading={isSubmitting} className="w-full">
        Send reset link
      </Button>
    </form>
  );
}
