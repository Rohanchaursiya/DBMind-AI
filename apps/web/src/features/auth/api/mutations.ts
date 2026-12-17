import { useMutation } from "@tanstack/react-query";
import { api, unwrap } from "@/shared/api/client";
import type { RegisterValues } from "../model/schemas";

// Forms show their own errors, so these mutations opt out of the global error toast.

export function useRegister() {
  return useMutation({
    mutationFn: (values: RegisterValues) => unwrap(api.POST("/api/v1/auth/register", { body: values })),
    meta: { handlesError: true },
  });
}

export function useVerifyEmail() {
  return useMutation({
    mutationFn: (token: string) => unwrap(api.POST("/api/v1/auth/verify-email", { body: { token } })),
    meta: { handlesError: true },
  });
}

export function useResendVerification() {
  return useMutation({
    mutationFn: (email: string) => unwrap(api.POST("/api/v1/auth/verify-email/resend", { body: { email } })),
    meta: { handlesError: true },
  });
}

export function useForgotPassword() {
  return useMutation({
    mutationFn: (email: string) => unwrap(api.POST("/api/v1/auth/password/forgot", { body: { email } })),
    meta: { handlesError: true },
  });
}

export function useResetPassword() {
  return useMutation({
    mutationFn: (input: { token: string; password: string }) =>
      unwrap(api.POST("/api/v1/auth/password/reset", { body: input })),
    meta: { handlesError: true },
  });
}
