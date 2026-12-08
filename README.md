# Evergreen & Ink — Christmas card sender

A small full-stack app for sending sealed Christmas cards. Senders sign in, write a card, and
receive a share link plus a one-time access code. The recipient needs no account: the link and the
code together unseal the card.

- **Front end:** React 18 + TypeScript + Vite, animated canvas snowfall, festive CSS theme.
- **Back end:** Java 21 + Spring Boot 3 (Web, Security, Data JPA), H2 in-memory database.

## What it does

1. A sender registers or signs in (email + password).
2. They write a card for a named recipient, with the recipient's email.
3. The API seals the card and returns:
   - a share link containing a 192-bit random token, and
   - an 8-character access code, shown **once**.
4. The recipient opens the link, enters the code, and the card is revealed with a snow-dusted
   greeting-card animation.
5. The sender sees when the card was first opened, how many times, and can rotate the code.

## Project layout

```
backend/
  src/main/java/com/example/christmas/
    auth/      registration, login, /me, DTOs
    card/      card entity, service, controller, attempt limiter
    security/  JWT issuing, JWT authentication filter
    user/      user entity, repository, email normalisation
    web/       error handling, health check
    config/    Spring Security + CORS configuration
  src/test/java/...            MockMvc integration tests
frontend/
  src/api/        typed fetch client with ApiError
  src/auth/       AuthContext (token persistence, session restore)
  src/components/ Snowfall canvas, header, auth guard, icons, ornaments
  src/pages/      Home, Auth, Dashboard, SharedCard, NotFound
  src/styles.css  design tokens, layout, animations, responsive rules
```

## Requirements

- **JDK 21** (`java -version` must report 21). Spring Boot 3.3 with `java.version=21` will not
  compile on 17 or older. Set `JAVA_HOME` to the JDK directory: the Maven wrapper does not fall
  back to `java` on `PATH`.
- **Node.js 18+** with npm.
- **Maven is optional**: `backend/` ships the Maven wrapper, which downloads Maven 3.9.9 on first
  use.

## Running it

### Backend (port 8080)

```bash
cd backend                 # the folder containing pom.xml - not backend/src
./mvnw spring-boot:run     # Windows PowerShell: .\mvnw.cmd spring-boot:run
```

Data lives in an in-memory H2 database and resets on restart. Health check:
`curl http://localhost:8080/api/health`.

### Front end (port 5173)

```bash
cd frontend
npm install
npm run dev
```

Vite proxies `/api` to `http://localhost:8080`, so no CORS setup is needed in development.

### Tests and builds

```bash
cd backend && ./mvnw test       # 24 integration tests
cd frontend && npm run build    # type-check + production bundle
```

## Troubleshooting

**`No plugin found for prefix 'spring-boot' in the current project`**
Maven found no `pom.xml` in the current directory. You are probably in `backend/src` or the
repository root. Run the command from `backend/`, or point at the POM explicitly:
`mvn -f backend/pom.xml spring-boot:run`.

**`invalid target release: 21` / `release version 21 not supported`**
Your `JAVA_HOME` points at an older JDK. Install JDK 21 and set `JAVA_HOME`, then reopen the
terminal. On Windows: `setx JAVA_HOME "C:\Program Files\Eclipse Adoptium\jdk-21..."`.

**`Port 8080 was already in use`**
Start on another port and point the front end at it:
`./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`, then run the front end with
`VITE_PROXY_TARGET=http://localhost:8081 npm run dev`.

**Front end loads but every request fails**
The API is not running, or it is on a different port than the Vite proxy target. Check
`http://localhost:8080/api/health` first.

**PowerShell blocks `npm` with an execution-policy error**
Use `npm.cmd install` and `npm.cmd run dev`.

## Configuration

| Variable | Default | Purpose |
| --- | --- | --- |
| `JWT_SECRET` | random per start | HMAC key for sender tokens (≥ 32 bytes). Set this in production. |
| `JWT_TTL_MINUTES` | `120` | Token lifetime. |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:4173` | Comma-separated allowed origins. |
| `SHARE_BASE_URL` | `http://localhost:5173/card` | Prefix used to build the share link. |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | H2 in-memory | Point at Postgres/MySQL for persistence. |
| `VITE_API_BASE` | empty (same origin) | API base URL when the front end is hosted separately. |
| `VITE_PROXY_TARGET` | `http://localhost:8080` | Dev-server proxy target. |

When `JWT_SECRET` is unset, a random key is generated at startup and a warning is logged; all
tokens are invalidated on restart.

## API

| Method | Path | Auth | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | — | Create a sender account, returns a JWT. |
| `POST` | `/api/auth/login` | — | Exchange credentials for a JWT. |
| `GET` | `/api/auth/me` | Bearer | Current sender. |
| `GET` | `/api/health` | — | Liveness probe. |
| `POST` | `/api/cards` | Bearer | Seal a card; returns share URL and one-time code. |
| `GET` | `/api/cards` | Bearer | The sender's own cards with open stats. |
| `GET` | `/api/cards/{id}` | Bearer | One owned card (404 for other senders' cards). |
| `POST` | `/api/cards/{id}/code` | Bearer | Rotate the access code; old code stops working. |
| `POST` | `/api/cards/shared/{token}/open` | share token + code | Reveal the card to the recipient. |

Example:

```bash
curl -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"noelle@example.com","password":"s3cret-Pass","displayName":"Noelle"}'

curl -X POST localhost:8080/api/cards \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"recipientName":"Rudolph","recipientEmail":"rudolph@example.com","message":"Merry Christmas!"}'

curl -X POST localhost:8080/api/cards/shared/$SHARE_TOKEN/open \
  -H 'Content-Type: application/json' -d '{"accessCode":"ABCD-EFGH"}'
```

## Security model

**Sender authentication.** Passwords are hashed with BCrypt. Login issues a short-lived HS256 JWT
sent as `Authorization: Bearer …`. The API is stateless: no sessions, no cookies. Every card query is
scoped to the authenticated sender, and other senders' cards return `404` rather than `403` so card
ids cannot be probed.

**Recipient authorization.** Recipients have no account. A card is addressed by a 192-bit random
share token, and opening it also requires an 8-character access code (40 bits, drawn from an alphabet
without `0/O/1/I`). Only the code's BCrypt hash is stored, and the plaintext is returned exactly once
at creation. The code is submitted in a `POST` body, not a URL, so it stays out of browser history,
proxy logs and referrers. Senders can rotate the code at any time.

**Brute-force protection.** Five wrong codes per share token within ten minutes locks that card for
the rest of the window (`429`). Sign-in is throttled the same way, on two axes: five failures per
account and twenty per client address, both per ten minutes. Failures are recorded for unknown
accounts too, so a `429` does not reveal whether an email exists, and a successful sign-in clears the
account's counter. Tracking state is bounded to avoid memory growth.

**Information leakage.** Login failures return one generic message and still run a BCrypt comparison
against a decoy hash, so response timing does not reveal whether an account exists. Unexpected
exceptions are logged server-side and answered with a generic `500`; stack traces and Spring error
details are disabled.

**Input handling.** All request bodies are validated (email format, password length, bounded names
and messages). React renders card text as text, so messages cannot inject markup.

**Known trade-offs.**

- The JWT is stored in `localStorage`, which is simple but readable by any XSS on the origin. For a
  higher-assurance deployment, move to an `HttpOnly`, `SameSite` cookie and add CSRF protection.
- The attempt limiter is in-memory, so it is per instance. Use a shared store (Redis) when running
  multiple replicas.
- The sign-in throttle keys the address bucket on the socket address. Behind a reverse proxy, enable
  forwarded headers (`server.forward-headers-strategy=framework`) so it sees the client, and make
  sure the proxy overwrites any incoming `X-Forwarded-For` rather than appending to it.
- H2 in-memory is for the demo; point `DB_URL` at a real database before deploying.
- Share links and codes are delivered by the sender out-of-band. Email delivery would be the natural
  next step, and should use a separate short-lived link rather than the raw code.
