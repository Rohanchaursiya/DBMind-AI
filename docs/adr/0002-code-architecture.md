# ADR 0002: Code architecture conventions

- Status: Accepted
- Date: 2026-12-17

## Context

Features are built one API per branch as vertical slices (contract, backend, UI, tests). Without
shared conventions, each slice would invent its own structure and the codebase would become
tightly coupled. These rules apply to every branch and are enforced by tooling where possible.

## Decision

### Backend (`apps/api`): modular monolith, hexagonal modules

```
ai.dbmind.api.<module>/
  package-info.java   @ApplicationModule
  web/                controllers implementing generated OpenAPI interfaces
  application/        one use-case class per operation + ports (interfaces)
  domain/             entities, value objects, domain events; no Spring, no persistence
  infrastructure/     JPA/JDBC repositories, adapters implementing ports
```

- **Boundaries are tested.** Spring Modulith's `ModularityTests` fails the build when a module uses
  another module's internals or modules form a cycle. Modules talk through published API packages
  (`@NamedInterface`) or domain events.
- **Contract first.** Change `contracts/openapi/openapi.yaml`, then implement the generated
  `ai.dbmind.contract.api.*Api` interface. DTOs are generated records; map them to commands at the
  web boundary. The contract is served at `/api/openapi.yaml`.
- **Optional means absent.** Responses leave out empty optional fields (`non_null`), matching the
  contract; clients check for `undefined`, never for `null`.
- **Errors.** Throw a `DomainException` subclass (`NotFoundException`, `ConflictException`, ...)
  with a stable `module.reason` code. `GlobalExceptionHandler` turns every failure, including
  validation and Spring Security errors, into RFC 9457 problem details with that `code`.
  Categories, not HTTP statuses, live in the domain.
- **Injected time and ids.** Use the `Clock` bean and `IdGenerator` (UUIDv7), never
  `Instant.now()` or `UUID.randomUUID()`, so logic is testable and ids sort by creation time.
- **Pagination.** List endpoints use keyset pagination: `PageQuery` in, `CursorPage` out, with
  the `limit`/`cursor` parameters and `PageInfo` schema from the contract.
- **Query keys are scoped by owner.** Everything about one connection's database lives under
  `["workspaces", id, "connections", id, ...]`. A feature that changes that database (a finished
  discovery) invalidates the whole scope without knowing which other features cache what.
- **SQL built from pieces** appends plain strings that start with a space (`" AND ..."`). Never
  append a text block: its leading indentation is stripped, which glues words together.
- **Audit.** Sensitive actions call `AuditTrail.record(...)` inside the same transaction.
  Metadata never contains secrets.
- **Security.** Deny by default. A module makes an endpoint public by declaring a `PublicEndpoints`
  bean next to its controller; `SecurityConfig` knows no module URLs.
- **Side effects through events.** Work that must not run inside the request's transaction (emails,
  later notifications and jobs) is triggered by a domain event handled by an
  `@ApplicationModuleListener`. Events are stored in `event_publication` (transactional outbox) and
  retried until the listener succeeds. Events carry ids, never secrets.
- **Outbound ports in the shared kernel.** Capabilities several modules need (`EmailSender`,
  `AuditTrail`) are ports in `shared`; adapters live in `shared.infrastructure`.
- **Persistence model is separate from the domain model.** JPA entities live in a module's
  `infrastructure` package and map to plain domain classes, so domain code has no JPA annotations.
- **Sessions.** A 15-minute HS256 JWT in an HttpOnly `dbmind_access` cookie (path `/api`), and an
  opaque rotating refresh token in an HttpOnly, SameSite=Strict `dbmind_refresh` cookie scoped to
  `/api/v1/auth`. Reusing a rotated refresh token revokes its whole family. CSRF uses the
  double-submit cookie (`XSRF-TOKEN` cookie, `X-XSRF-TOKEN` header). Code reads the signed-in user
  through `CurrentUser`, never through Spring Security directly.
- **Secrets.** Connection secrets are sealed by the `CredentialVault` port (Tink AES-256-GCM, with
  the connection id as associated data) and never appear in responses, logs or audit metadata.
  Records that hold secrets override `toString()` to redact them.
- **Outbound connections (SSRF).** Users choose the hosts the API connects to. Every host (each
  MongoDB host, and the targets of `mongodb+srv` records) is resolved and checked by `HostPolicy`
  first: link-local (cloud metadata), multicast and reserved addresses are always refused; loopback
  and private networks only with `CONNECTIONS_ALLOW_PRIVATE_NETWORKS=true` (development,
  self-hosting). Drivers resolve names again when connecting, so production also blocks these ranges
  with network egress rules. A stored secret is only reused for the server it was saved for.
- **Tenancy.** Tenant-scoped URLs are `/api/v1/workspaces/{workspaceId}/...`. Every use case that
  touches workspace data starts with `WorkspaceAccess.require(workspaceId, minimumRole)` (from the
  workspace module's `api` package): non-members get 404, never 403; members with a weaker role
  get 403 `workspace.forbidden`. Roles: OWNER > ADMIN > MEMBER > VIEWER.

### Frontend: three layers, component-based

```
packages/ui/              design system: primitives, patterns, layout, tokens (Storybook)
apps/web/src/app/         composition root: providers, router, layout, route pages
apps/web/src/features/X/  api/ (query hooks), components/, hooks/, model/, pages/, index.ts
apps/web/src/shared/      api client, error handling, test utilities
```

- **Dependency direction** `app -> features -> shared`, and `ui` depends on nothing in the app.
  A feature is imported only through its `index.ts`. Enforced by `eslint-plugin-boundaries`.
- **Presentational vs container.** Components render props; data comes from hooks; containers
  and pages wire the two. Async views handle loading, error, empty and data states.
- **Workspace in the URL.** App pages live under `/w/$workspaceId/...`, so links and reloads keep
  the workspace. `/` opens the last used workspace. Sidebar entries carry their full typed route
  path, so every link is checked by the compiler.
- **Heavy pages load on demand.** Schema Explorer (React Flow, ELK) is a lazy chunk; ELK lays out in
  a Web Worker so large diagrams never freeze the page; Vite pre-bundles these dependencies.
- **Server state** only in TanStack Query, with a query-key factory per feature. URL state in the
  router. No global store until there is a real need.
- **Errors.** Every failed call is an `ApiError` with the server's `code`. Queries render
  `ErrorState`; mutations toast unless `meta.handlesError` is set; 4xx responses are not retried.
- **Sessions.** The API client adds the CSRF header and, on a 401, refreshes the session once
  (shared by concurrent requests) and replays the request. If that fails, the query client sends
  the user to sign-in, unless the query is marked `meta.allowAnonymous`. Route guards
  (`requireSignedIn`, `redirectIfSignedIn`) protect pages; post-login redirects go through
  `safeRedirect`.
- **Styling** with design tokens only (`bg-surface`, `text-muted-foreground`), `cva` for variants,
  `cn()` to merge classes. Props are `type` aliases.
- **Tests.** Vitest + Testing Library with MSW (unhandled requests fail the test), Storybook story
  per design-system component, one Playwright smoke test per slice.

### Tooling

- TypeScript 5.9 everywhere via the pnpm catalog (see ADR 0001), ESLint 9 with
  typescript-eslint `strictTypeChecked`, jsx-a11y, react-hooks and boundaries; Prettier with
  Tailwind class sorting; Husky + lint-staged on commit.

## Consequences

- New modules and features follow a known shape, so reviews focus on behaviour, not structure.
- Some boilerplate per slice (use-case class, mapper, query keys) in exchange for loose coupling.
- ESLint 9 is used because eslint-plugin-jsx-a11y does not support ESLint 10 yet.
