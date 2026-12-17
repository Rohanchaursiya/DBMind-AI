import { z } from "zod";

// Mirrors the API contract (RegisterRequest) so users see problems before submitting.
export const PASSWORD_MIN = 12;
export const PASSWORD_MAX = 128;

export const emailSchema = z.email("Enter a valid email address.").max(254, "Use at most 254 characters.");

const newPasswordSchema = z
  .string()
  .min(PASSWORD_MIN, `Use at least ${PASSWORD_MIN} characters.`)
  .max(PASSWORD_MAX, `Use at most ${PASSWORD_MAX} characters.`);

export const registerSchema = z.object({
  displayName: z.string().trim().min(1, "Enter your name.").max(100, "Use at most 100 characters."),
  email: emailSchema,
  password: newPasswordSchema,
});
export type RegisterValues = z.infer<typeof registerSchema>;

export const loginSchema = z.object({
  email: emailSchema,
  password: z.string().min(1, "Enter your password."),
});
export type LoginValues = z.infer<typeof loginSchema>;

export const forgotPasswordSchema = z.object({ email: emailSchema });
export type ForgotPasswordValues = z.infer<typeof forgotPasswordSchema>;

export const resetPasswordSchema = z
  .object({ password: newPasswordSchema, confirmPassword: z.string() })
  .refine((values) => values.password === values.confirmPassword, {
    error: "The passwords do not match.",
    path: ["confirmPassword"],
  });
export type ResetPasswordValues = z.infer<typeof resetPasswordSchema>;

export const resendSchema = z.object({ email: emailSchema });
export type ResendValues = z.infer<typeof resendSchema>;

/** Search params of the auth routes, validated by the router. */
export const checkEmailSearchSchema = z.object({ email: z.string().optional() });
export const verifyEmailSearchSchema = z.object({ token: z.string().optional() });
export const loginSearchSchema = z.object({ redirect: z.string().optional() });
export const resetPasswordSearchSchema = z.object({ token: z.string().optional() });
