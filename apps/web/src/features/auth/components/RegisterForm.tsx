import { Alert, Button, FormField, Input, PasswordInput } from "@dbmind/ui";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { applyServerErrors } from "@/shared/forms/server-errors";
import { PASSWORD_MIN, type RegisterValues, registerSchema } from "../model/schemas";

type RegisterFormProps = {
  /** Resolves on success; rejects with the API error, which the form displays. */
  onSubmit: (values: RegisterValues) => Promise<unknown>;
};

const FIELDS = ["displayName", "email", "password"] as const;

export function RegisterForm({ onSubmit }: RegisterFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { displayName: "", email: "", password: "" },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await onSubmit(values);
    } catch (error) {
      applyServerErrors(error, setError, FIELDS);
    }
  });

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="grid gap-4">
      {errors.root?.message && <Alert tone="danger" title={errors.root.message} />}
      <FormField label="Name" error={errors.displayName?.message}>
        <Input autoComplete="name" {...register("displayName")} />
      </FormField>
      <FormField label="Work email" error={errors.email?.message}>
        <Input type="email" autoComplete="email" {...register("email")} />
      </FormField>
      <FormField
        label="Password"
        description={`At least ${PASSWORD_MIN} characters. A passphrase works well.`}
        error={errors.password?.message}
      >
        <PasswordInput autoComplete="new-password" {...register("password")} />
      </FormField>
      <Button type="submit" loading={isSubmitting} className="w-full">
        Create account
      </Button>
    </form>
  );
}
