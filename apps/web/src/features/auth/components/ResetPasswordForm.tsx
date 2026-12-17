import { Alert, Button, FormField, Input } from "@dbmind/ui";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { applyServerErrors } from "@/shared/forms/server-errors";
import { PASSWORD_MIN, type ResetPasswordValues, resetPasswordSchema } from "../model/schemas";

type ResetPasswordFormProps = {
  onSubmit: (password: string) => Promise<unknown>;
};

export function ResetPasswordForm({ onSubmit }: ResetPasswordFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<ResetPasswordValues>({
    resolver: zodResolver(resetPasswordSchema),
    defaultValues: { password: "", confirmPassword: "" },
  });

  const submit = handleSubmit(async ({ password }) => {
    try {
      await onSubmit(password);
    } catch (error) {
      applyServerErrors(error, setError, ["password"]);
    }
  });

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="grid gap-4">
      {errors.root?.message && <Alert tone="danger" title={errors.root.message} />}
      <FormField
        label="New password"
        description={`At least ${PASSWORD_MIN} characters. A passphrase works well.`}
        error={errors.password?.message}
      >
        <Input type="password" autoComplete="new-password" {...register("password")} />
      </FormField>
      <FormField label="Confirm new password" error={errors.confirmPassword?.message}>
        <Input type="password" autoComplete="new-password" {...register("confirmPassword")} />
      </FormField>
      <Button type="submit" loading={isSubmitting} className="w-full">
        Change password
      </Button>
    </form>
  );
}
