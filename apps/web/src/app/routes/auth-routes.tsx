import { Button } from "@dbmind/ui";
import { createRoute, Link, useNavigate } from "@tanstack/react-router";
import {
  CheckEmailPage,
  checkEmailSearchSchema,
  ForgotPasswordPage,
  LoginPage,
  loginSearchSchema,
  RegisterPage,
  ResetPasswordPage,
  resetPasswordSearchSchema,
  VerifyEmailPage,
  verifyEmailSearchSchema,
} from "@/features/auth";
import { CreateWorkspacePage } from "@/features/workspaces";
import { safeRedirect } from "@/shared/lib/safe-redirect";
import { redirectIfSignedIn, requireSignedIn } from "./guards";
import { authLayoutRoute } from "./root";

// The router owns URLs and navigation; feature pages receive what they need as props.

export const loginRoute = createRoute({
  getParentRoute: () => authLayoutRoute,
  path: "/login",
  validateSearch: loginSearchSchema,
  beforeLoad: (args) => redirectIfSignedIn(args),
  component: function LoginRoute() {
    const navigate = useNavigate();
    const { redirect } = loginRoute.useSearch();
    return (
      <LoginPage
        onSignedIn={() => void navigate({ href: safeRedirect(redirect), replace: true })}
        onEmailNotVerified={(email) => void navigate({ to: "/check-email", search: { email } })}
        forgotPasswordAction={
          <Link to="/forgot-password" className="font-medium text-primary hover:underline">
            Forgot password?
          </Link>
        }
        footer={
          <>
            New to DBMind?{" "}
            <Link to="/register" className="font-medium text-primary hover:underline">
              Create an account
            </Link>
          </>
        }
      />
    );
  },
});

export const registerRoute = createRoute({
  getParentRoute: () => authLayoutRoute,
  path: "/register",
  beforeLoad: (args) => redirectIfSignedIn(args),
  component: function RegisterRoute() {
    const navigate = useNavigate();
    return (
      <RegisterPage
        onRegistered={(email) => void navigate({ to: "/check-email", search: { email } })}
        footer={
          <>
            Already have an account?{" "}
            <Link to="/login" className="font-medium text-primary hover:underline">
              Sign in
            </Link>
          </>
        }
      />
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
            <Link to="/login">Sign in</Link>
          </Button>
        }
      />
    );
  },
});

export const forgotPasswordRoute = createRoute({
  getParentRoute: () => authLayoutRoute,
  path: "/forgot-password",
  component: function ForgotPasswordRoute() {
    return (
      <ForgotPasswordPage
        footer={
          <Link to="/login" className="font-medium text-primary hover:underline">
            Back to sign in
          </Link>
        }
      />
    );
  },
});

export const resetPasswordRoute = createRoute({
  getParentRoute: () => authLayoutRoute,
  path: "/reset-password",
  validateSearch: resetPasswordSearchSchema,
  component: function ResetPasswordRoute() {
    const { token } = resetPasswordRoute.useSearch();
    return (
      <ResetPasswordPage
        token={token}
        signInAction={
          <Button asChild className="w-full">
            <Link to="/login">Sign in</Link>
          </Button>
        }
        requestNewLinkAction={
          <Button asChild variant="outline" className="w-full">
            <Link to="/forgot-password">Send a new link</Link>
          </Button>
        }
      />
    );
  },
});

export const createWorkspaceRoute = createRoute({
  getParentRoute: () => authLayoutRoute,
  path: "/workspaces/new",
  beforeLoad: (args) => requireSignedIn(args),
  component: function CreateWorkspaceRoute() {
    const navigate = useNavigate();
    return (
      <CreateWorkspacePage
        onCreated={(workspaceId) => void navigate({ to: "/w/$workspaceId", params: { workspaceId } })}
      />
    );
  },
});

export const authRoutes = [
  createWorkspaceRoute,
  loginRoute,
  registerRoute,
  checkEmailRoute,
  verifyEmailRoute,
  forgotPasswordRoute,
  resetPasswordRoute,
];
