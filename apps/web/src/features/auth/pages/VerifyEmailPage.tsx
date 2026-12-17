import { Alert, Button } from "@dbmind/ui";
import type { ReactNode } from "react";
import { errorMessage } from "@/shared/api/error-messages";
import { useResendVerification, useVerifyEmail } from "../api/mutations";
import { AuthCard } from "../components/AuthCard";
import { ResendVerificationForm } from "../components/ResendVerificationForm";

type VerifyEmailPageProps = {
  token?: string | undefined;
  /** Rendered once the email is confirmed, e.g. a link onward. */
  continueAction: ReactNode;
};

/**
 * Confirms on a button press rather than on page load: some email security scanners open links,
 * and they would otherwise use up the one-time token before the person does.
 */
export function VerifyEmailPage({ token, continueAction }: VerifyEmailPageProps) {
  const verify = useVerifyEmail();
  const resend = useResendVerification();

  if (verify.isSuccess) {
    return (
      <AuthCard title="Email confirmed" description="Your account is ready.">
        {continueAction}
      </AuthCard>
    );
  }

  if (!token || verify.isError) {
    return (
      <AuthCard
        title="This link does not work"
        description="It may have expired or already been used. Enter your email to get a new one."
      >
        <div className="grid gap-4">
          {verify.isError && <Alert tone="danger" title={errorMessage(verify.error)} />}
          <ResendVerificationForm onSubmit={(email) => resend.mutateAsync(email)} />
        </div>
      </AuthCard>
    );
  }

  return (
    <AuthCard title="Confirm your email" description="One click and your account is ready.">
      <Button
        className="w-full"
        loading={verify.isPending}
        onClick={() => {
          verify.mutate(token);
        }}
      >
        Confirm email
      </Button>
    </AuthCard>
  );
}
