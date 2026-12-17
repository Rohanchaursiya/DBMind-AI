// @ts-check
import js from "@eslint/js";
import boundaries from "eslint-plugin-boundaries";
import jsxA11y from "eslint-plugin-jsx-a11y";
import reactHooks from "eslint-plugin-react-hooks";
import storybook from "eslint-plugin-storybook";
import globals from "globals";
import tseslint from "typescript-eslint";

export default tseslint.config(
  {
    ignores: [
      "**/dist/**",
      "**/build/**",
      "**/storybook-static/**",
      "**/playwright-report/**",
      "**/test-results/**",
      "**/node_modules/**",
      "packages/api-client/src/schema.d.ts",
      "apps/api/**",
      "apps/collector/**",
      "apps/ai/**",
      "libs/**",
      "infra/**",
    ],
  },

  js.configs.recommended,
  ...tseslint.configs.strictTypeChecked,
  ...tseslint.configs.stylisticTypeChecked,
  {
    languageOptions: {
      parserOptions: { projectService: true, tsconfigRootDir: import.meta.dirname },
      globals: { ...globals.browser },
    },
    rules: {
      // Props are often unions, which only `type` can express, so use `type` everywhere.
      "@typescript-eslint/consistent-type-definitions": ["error", "type"],
      "@typescript-eslint/consistent-type-imports": ["error", { fixStyle: "inline-type-imports" }],
      "@typescript-eslint/no-unused-vars": ["error", { argsIgnorePattern: "^_", varsIgnorePattern: "^_" }],
      "@typescript-eslint/restrict-template-expressions": ["error", { allowNumber: true }],
      "no-console": ["error", { allow: ["warn", "error"] }],
      eqeqeq: ["error", "always"],
    },
  },

  // React
  {
    files: ["**/*.tsx"],
    ...jsxA11y.flatConfigs.strict,
  },
  reactHooks.configs.flat["recommended-latest"],

  // Design system: may depend only on itself and third-party libraries.
  {
    files: ["packages/ui/src/**/*.{ts,tsx}"],
    rules: {
      "no-restricted-imports": [
        "error",
        {
          patterns: [
            { group: ["@dbmind/web", "@/*", "**/apps/**"], message: "@dbmind/ui must not depend on apps." },
          ],
        },
      ],
    },
  },

  // Web app layers: app -> features -> shared. A feature is used only through its index.ts.
  {
    files: ["apps/web/src/**/*.{ts,tsx}"],
    plugins: { boundaries },
    settings: {
      "import/resolver": { typescript: { project: "apps/web/tsconfig.json" } },
      "boundaries/root-path": "apps/web",
      "boundaries/elements": [
        { type: "app", pattern: "src/app" },
        { type: "feature", pattern: "src/features/*", capture: ["featureName"] },
        { type: "shared", pattern: "src/shared" },
      ],
    },
    rules: {
      "boundaries/dependencies": [
        "error",
        {
          default: "disallow",
          policies: [
            { allow: { dependency: { relationship: { to: "internal" } } } },
            {
              from: { element: { type: "app" } },
              allow: { to: { element: { types: ["feature", "shared"] } } },
            },
            { from: { element: { type: "feature" } }, allow: { to: { element: { type: "shared" } } } },
            {
              from: { element: { type: "feature" } },
              allow: { to: { element: { type: "feature", fileInternalPath: "index.ts" } } },
            },
            {
              from: { element: { types: ["app", "feature"] } },
              disallow: { to: { element: { type: "feature", fileInternalPath: "!index.ts" } } },
              message: "Import features only through their index.ts (their public API).",
            },
          ],
        },
      ],
    },
  },

  // Tests and stories may reach into internals.
  {
    files: ["**/*.test.{ts,tsx}", "**/*.stories.tsx", "apps/web/src/shared/test/**"],
    rules: {
      "boundaries/dependencies": "off",
      "@typescript-eslint/no-non-null-assertion": "off",
    },
  },
  ...storybook.configs["flat/recommended"],

  // Config files run in Node.
  {
    files: ["**/*.config.{js,ts}", "**/.storybook/**", "**/vitest.setup.ts", "**/e2e/**"],
    languageOptions: { globals: { ...globals.node } },
  },
  {
    files: ["**/*.js"],
    ...tseslint.configs.disableTypeChecked,
  },
);
