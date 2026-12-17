/**
 * Only same-site paths are allowed as post-login destinations; anything else (full URLs,
 * protocol-relative `//evil.com`, `javascript:`) falls back, preventing open redirects.
 */
export function safeRedirect(target: unknown, fallback = "/"): string {
  if (
    typeof target !== "string" ||
    !target.startsWith("/") ||
    target.startsWith("//") ||
    target.startsWith("/\\")
  ) {
    return fallback;
  }
  return target;
}
