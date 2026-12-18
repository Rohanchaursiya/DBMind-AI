import { Alert, Button, FormField, Input, PasswordInput } from "@dbmind/ui";
import { zodResolver } from "@hookform/resolvers/zod";
import type { ReactNode } from "react";
import { useForm } from "react-hook-form";
import { applyServerErrors } from "@/shared/forms/server-errors";
import { type LoginValues, loginSchema } from "../model/schemas";

type LoginFormProps = {
  onSubmit: (values: LoginValues) => Promise<unknown>;
  /** Rendered under the password field, e.g. a "Forgot password?" link. */
  forgotPasswordAction?: ReactNode;
};

export function LoginForm({ onSubmit, forgotPasswordAction }: LoginFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: "", password: "" },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await onSubmit(values);
    } catch (error) {
      applyServerErrors(error, setError, ["email", "password"]);
    }
  });

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="grid gap-4">
      {errors.root?.message && <Alert tone="danger" title={errors.root.message} />}
      <FormField label="Email" error={errors.email?.message}>
        <Input type="email" autoComplete="username" {...register("email")} />
      </FormField>
      <FormField label="Password" error={errors.password?.message}>
        <PasswordInput autoComplete="current-password" {...register("password")} />
      </FormField>
      {forgotPasswordAction && <div className="-mt-2 text-right text-sm">{forgotPasswordAction}</div>}
      <Button type="submit" loading={isSubmitting} className="w-full">
        Sign in
      </Button>
    </form>
  );
}
