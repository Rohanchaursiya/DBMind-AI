import type { ReactNode } from "react";
import { useForgotPassword } from "../api/mutations";
import { AuthCard } from "../components/AuthCard";
import { ForgotPasswordForm } from "../components/ForgotPasswordForm";

type ForgotPasswordPageProps = {
  footer?: ReactNode;
};

export function ForgotPasswordPage({ footer }: ForgotPasswordPageProps) {
  const forgotPassword = useForgotPassword();
  return (
    <AuthCard
      title="Reset your password"
      description="Enter your email and we will send you a link to choose a new password."
      footer={footer}
    >
      <ForgotPasswordForm onSubmit={(email) => forgotPassword.mutateAsync(email)} />
    </AuthCard>
  );
}
