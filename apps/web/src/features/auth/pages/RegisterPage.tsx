import { useRegister } from "../api/mutations";
import { AuthCard } from "../components/AuthCard";
import { RegisterForm } from "../components/RegisterForm";

type RegisterPageProps = {
  /** Called after the API accepts the registration. The router decides where to go next. */
  onRegistered: (email: string) => void;
};

export function RegisterPage({ onRegistered }: RegisterPageProps) {
  const registration = useRegister();

  return (
    <AuthCard
      title="Create your account"
      description="Connect your databases and understand them in minutes."
    >
      <RegisterForm
        onSubmit={async (values) => {
          await registration.mutateAsync(values);
          onRegistered(values.email);
        }}
      />
    </AuthCard>
  );
}
