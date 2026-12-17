import { Button } from "@dbmind/ui";
import { createRoute, Link, useNavigate } from "@tanstack/react-router";
import {
  CheckEmailPage,
  checkEmailSearchSchema,
  RegisterPage,
  VerifyEmailPage,
  verifyEmailSearchSchema,
} from "@/features/auth";
import { authLayoutRoute } from "./root";

// The router owns URLs and navigation; feature pages receive what they need as props.

export const registerRoute = createRoute({
  getParentRoute: () => authLayoutRoute,
  path: "/register",
  component: function RegisterRoute() {
    const navigate = useNavigate();
    return (
      <RegisterPage onRegistered={(email) => void navigate({ to: "/check-email", search: { email } })} />
    );
  },
});

export const checkEmailRoute = createRoute({
  getParentRoute: () => authLayoutRoute,
  path: "/check-email",
  validateSearch: checkEmailSearchSchema,
  component: function CheckEmailRoute() {
    const { email } = checkEmailRoute.useSearch();
    return <CheckEmailPage email={email} />;
  },
});

export const verifyEmailRoute = createRoute({
  getParentRoute: () => authLayoutRoute,
  path: "/verify-email",
  validateSearch: verifyEmailSearchSchema,
  component: function VerifyEmailRoute() {
    const { token } = verifyEmailRoute.useSearch();
    return (
      <VerifyEmailPage
        token={token}
        continueAction={
          <Button asChild className="w-full">
            <Link to="/">Continue to DBMind</Link>
          </Button>
        }
      />
    );
  },
});

export const authRoutes = [registerRoute, checkEmailRoute, verifyEmailRoute];
