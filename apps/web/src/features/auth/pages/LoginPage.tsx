import type { ReactNode } from "react";
import { ApiError } from "@/shared/api/api-error";
import { useLogin } from "../api/session";
import { AuthCard } from "../components/AuthCard";
import { LoginForm } from "../components/LoginForm";

type LoginPageProps = {
  onSignedIn: () => void;
  /** The account exists but its email is not confirmed yet. */
  onEmailNotVerified: (email: string) => void;
  forgotPasswordAction?: ReactNode;
  footer?: ReactNode;
};

export function LoginPage({ onSignedIn, onEmailNotVerified, forgotPasswordAction, footer }: LoginPageProps) {
  const login = useLogin();

  return (
    <AuthCard title="Sign in" description="Welcome back to DBMind AI." footer={footer}>
      <LoginForm
        forgotPasswordAction={forgotPasswordAction}
        onSubmit={async (values) => {
          try {
            await login.mutateAsync(values);
          } catch (error) {
            if (error instanceof ApiError && error.code === "auth.email_not_verified") {
              onEmailNotVerified(values.email);
              return;
            }
            throw error;
          }
          onSignedIn();
        }}
      />
    </AuthCard>
  );
}
