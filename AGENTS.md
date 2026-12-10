# AGENTS.md

Repository notes for future agent sessions.

## Commands

| Task | Command |
| --- | --- |
| Backend dev server | `cd backend && mvn spring-boot:run` |
| Backend tests | `cd backend && mvn test` |
| Backend package | `cd backend && mvn -DskipTests package` |
| Frontend dev server | `cd frontend && npm run dev` |
| Frontend type-check | `cd frontend && npm run typecheck` |
| Frontend build | `cd frontend && npm run build` |

The backend listens on `:8080`, the front end on `:5173` and proxies `/api` to the backend.

## Architecture

- `backend/src/main/java/com/example/christmas` is split by feature: `auth`, `card`, `security`,
  `user`, `web`, `config`.
- Controllers stay thin; all rules live in `AuthService` and `CardService`.
- Request/response bodies are Java `record`s under each feature's `dto` package.
- Errors are thrown as `ApiException` (status + message) and rendered by `ApiExceptionHandler` as
  `{ status, message, fieldErrors? }`.
- Authentication is stateless JWT: `JwtAuthenticationFilter` resolves the bearer token and sets the
  `User` entity as the `@AuthenticationPrincipal`.
- Card ownership is enforced in `CardService` via `findByIdAndSenderId`, returning `404` so ids
  cannot be probed. Receivers are authorized by share token + access code.
- `frontend/src/components/CardFace.tsx` is the only renderer of the card face; the recipient page
  and the dashboard live preview both use it, so the preview cannot drift from what is sent.
- Card appearance is two enums on `Card` (`template`, `language`) plus `font`, all stored by name
  and returned with the card. `frontend/src/cardTemplates.ts` and `cardFonts.ts` map those names to
  class names; fonts are self-hosted under `frontend/src/assets/fonts`.

## Conventions

- Never store plaintext passwords or access codes; use the injected `PasswordEncoder` (BCrypt).
- Never put secrets in source. Configuration comes from `application.yml` with env overrides.
- New endpoints need a validation-annotated DTO and an integration test in
  `backend/src/test/java/com/example/christmas`.
- Tests use `MockMvc` against the real Spring context and H2, with unique emails per test
  (`UUID`) because the context is shared between test methods.
- Front end: keep components small, use the typed `api` client, and surface errors through
  `ApiError` (`status`, `message`, `fieldErrors`).
- All animation must degrade gracefully under `prefers-reduced-motion`.
- Free text that a recipient will read (card message, recipient name, sender name) may not carry a
  web address. Put `@NoLinks` on the field; `Links` holds the single rule and `LinksTest` pins the
  false-positive cases.
- Anything that ends up in CSS is an enum, never a string: the font choice becomes a fixed
  `font-*` class that sets `--card-font`. Do not build `font-family` or `style` values from request
  data.

## Gotchas

- H2 is in-memory: data resets on backend restart.
- The access code is displayed only once; senders rotate it via `POST /api/cards/{id}/code`.
- The attempt limiter is in-memory and per instance.
- CSRF is disabled on purpose (`@SuppressWarnings("java:S4502")` in `SecurityConfig`): credentials
  live in the `Authorization` header and nothing is stored in a cookie or a session. If you add
  cookie- or session-based auth, re-enable CSRF and update `StatelessAuthTest`, which pins the
  premise by asserting that login issues no `Set-Cookie` and authenticated calls create no session.
- When running behind another origin, set `CORS_ALLOWED_ORIGINS` and `SHARE_BASE_URL`.
