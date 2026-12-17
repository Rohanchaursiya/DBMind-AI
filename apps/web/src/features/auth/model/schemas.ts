import { z } from "zod";

// Mirrors the API contract (RegisterRequest) so users see problems before submitting.
export const PASSWORD_MIN = 12;
export const PASSWORD_MAX = 128;

export const emailSchema = z.email("Enter a valid email address.").max(254, "Use at most 254 characters.");

export const registerSchema = z.object({
  displayName: z.string().trim().min(1, "Enter your name.").max(100, "Use at most 100 characters."),
  email: emailSchema,
  password: z
    .string()
    .min(PASSWORD_MIN, `Use at least ${PASSWORD_MIN} characters.`)
    .max(PASSWORD_MAX, `Use at most ${PASSWORD_MAX} characters.`),
});
export type RegisterValues = z.infer<typeof registerSchema>;

export const resendSchema = z.object({ email: emailSchema });
export type ResendValues = z.infer<typeof resendSchema>;

/** Search params of the auth routes, validated by the router. */
export const checkEmailSearchSchema = z.object({ email: z.string().optional() });
export const verifyEmailSearchSchema = z.object({ token: z.string().optional() });
