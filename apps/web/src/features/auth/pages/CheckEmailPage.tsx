import { useResendVerification } from "../api/mutations";
import { AuthCard } from "../components/AuthCard";
import { ResendVerificationForm } from "../components/ResendVerificationForm";

type CheckEmailPageProps = {
  email?: string | undefined;
};

export function CheckEmailPage({ email }: CheckEmailPageProps) {
  const resend = useResendVerification();

  return (
    <AuthCard
      title="Check your email"
      description={
        email ? (
          <>
            We sent a confirmation link to <strong className="text-foreground">{email}</strong>. It expires in
            24 hours.
          </>
        ) : (
          "We sent you a confirmation link. It expires in 24 hours."
        )
      }
    >
      <div className="grid gap-3">
        <p className="text-sm text-muted-foreground">
          Did not get it? Check your spam folder or send a new one.
        </p>
        <ResendVerificationForm defaultEmail={email} onSubmit={(value) => resend.mutateAsync(value)} />
      </div>
    </AuthCard>
  );
}
