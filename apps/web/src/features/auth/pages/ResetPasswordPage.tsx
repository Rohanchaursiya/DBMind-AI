import { Alert } from "@dbmind/ui";
import type { ReactNode } from "react";
import { ApiError } from "@/shared/api/api-error";
import { useResetPassword } from "../api/mutations";
import { AuthCard } from "../components/AuthCard";
import { ResetPasswordForm } from "../components/ResetPasswordForm";

type ResetPasswordPageProps = {
  token?: string | undefined;
  /** Shown after the password is changed, e.g. a link to sign in. */
  signInAction: ReactNode;
  /** Shown when the link is unusable, e.g. a link to request a new one. */
  requestNewLinkAction: ReactNode;
};

export function ResetPasswordPage({ token, signInAction, requestNewLinkAction }: ResetPasswordPageProps) {
  const resetPassword = useResetPassword();
  const rejection =
    resetPassword.error instanceof ApiError && resetPassword.error.code === "auth.reset_token_invalid"
      ? resetPassword.error
      : undefined;

  if (resetPassword.isSuccess) {
    return (
      <AuthCard
        title="Password changed"
        description="You have been signed out everywhere. Sign in with your new password."
      >
        {signInAction}
      </AuthCard>
    );
  }

  if (!token || rejection) {
    return (
      <AuthCard
        title="This link does not work"
        description="Reset links expire after 1 hour and can be used once."
      >
        <div className="grid gap-4">
          {rejection && <Alert tone="danger" title={rejection.message} />}
          {requestNewLinkAction}
        </div>
      </AuthCard>
    );
  }

  return (
    <AuthCard title="Choose a new password">
      <ResetPasswordForm
        onSubmit={async (password) => {
          try {
            await resetPassword.mutateAsync({ token, password });
          } catch (error) {
            // An unusable link switches the page to its own state; other errors show in the form.
            if (!(error instanceof ApiError && error.code === "auth.reset_token_invalid")) {
              throw error;
            }
          }
        }}
      />
    </AuthCard>
  );
}
