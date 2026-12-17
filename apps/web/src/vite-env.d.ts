/// <reference types="vite/client" />

// Declaration merging with Vite's types requires `interface`.
/* eslint-disable @typescript-eslint/consistent-type-definitions */
interface ImportMetaEnv {
  /** API origin when it differs from the web app's origin. Defaults to same-origin. */
  readonly VITE_API_BASE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
