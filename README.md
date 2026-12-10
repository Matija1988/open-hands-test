# Evergreen & Ink — Christmas card sender

A small full-stack app for sending sealed Christmas cards. Senders sign in, write a card, and
receive a share link plus a one-time access code. The recipient needs no account: the link and the
code together unseal the card.

- **Front end:** React 18 + TypeScript + Vite, animated canvas snowfall, festive CSS theme.
- **Back end:** Java 21 + Spring Boot 3 (Web, Security, Data JPA), SQLite database file.

## What it does

1. A sender registers or signs in (email + password).
2. They write a card for a named recipient, with the recipient's email, and pick one of four
   designs: Classic (cream paper), Midnight (night sky), Frost (ice blue) or Candy cane
   (evergreen stripes). They also pick the language of the card — English, Croatian or German —
   and the typeface its text is set in: Elegant, Calligraphy, Festive or Handwritten. A live
   preview sits in the form between those choices and the message box, showing the card as the
   recipient will see it and following every change of design, font, wording and card language
   as they type.
3. The API seals the card, emails the recipient a link and code, and returns:
   - a share link containing a 192-bit random token, and
   - an 8-character access code, shown **once**.
4. The recipient opens the link, enters the code, and the card is revealed with a snow-dusted
   greeting-card animation. The sender can always hand over the link and code instead, which is
   what the UI falls back to when email delivery fails.
5. The sender sees when the card was first opened, how many times, and can rotate the code.
6. Anyone can also play **Sleigh Run** at `/game`: fly Santa over the village, drop presents on the
   good children and dodge the rocks the others throw. The score lives on screen and nowhere else.

## Project layout

```
backend/
  src/main/java/com/example/christmas/
    auth/      registration, login, /me, DTOs
    card/      card entity, service, controller, attempt limiter
    mail/      Lettr client, card invitation rendering, delivery status
    security/  JWT issuing, JWT authentication filter, attempt limiter
    user/      user entity, repository, email normalisation
    validation/ the no-links constraint and its detector
    web/       error handling, health check
    config/    Spring Security, CORS, rate limits, mail properties
  src/test/java/...            MockMvc integration tests
frontend/
  src/api/        typed fetch client with ApiError
  src/auth/       AuthContext (token persistence, session restore)
  src/components/ Snowfall canvas, header, auth guard, icons, ornaments, card face
                  (one renderer shared by the recipient page and the composer preview)
  src/game/       sleigh game: engine (simulation), render (canvas art), SleighGame (React shell)
  src/pages/      Home, Auth, Dashboard, SharedCard, Game, NotFound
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

Data lives in a SQLite file, `christmas.db` in the working directory, and survives restarts.
Delete the file to start over. Health check: `curl http://localhost:8080/api/health`.

The schema is `backend/src/main/resources/schema.sql`, applied on startup. It is hand-written because
Hibernate's SQLite dialect emits no foreign keys, and SQLite cannot add one to an existing table, so
the `card -> app_user` reference exists only if the DDL declares it.

To back the file up, stop the app first, or let SQLite copy it:
`sqlite3 christmas.db ".backup christmas-backup.db"`. Copying `christmas.db` while the app is writing
can capture a torn page set, and the rollback journal that would make the copy consistent is not part
of it.

SQLite allows one writer at a time, so the connection pool is capped at one connection: statements
queue instead of failing with `SQLITE_BUSY`. That is ample for a single instance, and the limit is
the reason to move to Postgres before running replicas.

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
| `DB_URL` | `jdbc:sqlite:christmas.db` | Database location. Its parent directory must exist. |
| `LETTR_API_KEY` | empty | API key for [Lettr](https://lettr.com). Empty disables sending. |
| `LETTR_BASE_URL` | `https://app.lettr.com/api` | Provider base URL; override for a stub in tests. |
| `MAIL_FROM` / `MAIL_FROM_NAME` | `cards@example.com` / `Christmas Cards` | Sender address, on a domain verified with Lettr. |
| `MAIL_TIMEOUT` | `10s` | Connect and read timeout for the provider call. |
| `MAIL_ENABLED` | `true` | Set `false` to skip sending entirely. |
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
| `POST` | `/api/cards` | Bearer | Seal a card; returns share URL, one-time code and `emailStatus`. Optional `template`, `language` and `font`. |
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
  -d '{"recipientName":"Rudolph","recipientEmail":"rudolph@example.com","message":"Merry Christmas!","template":"MIDNIGHT","language":"HR","font":"SCRIPT"}'

curl -X POST localhost:8080/api/cards/shared/$SHARE_TOKEN/open \
  -H 'Content-Type: application/json' -d '{"accessCode":"ABCD-EFGH"}'
```

`template` is one of `CLASSIC`, `MIDNIGHT`, `FROST` or `CANDY_CANE`, `language` is one of `EN`,
`HR` or `DE`, and `font` is one of `ELEGANT`, `SCRIPT`, `FESTIVE` or `HANDWRITTEN`. All three are
optional and default to `CLASSIC`, `EN` and `ELEGANT`, so existing clients keep working; an unknown
value is rejected with 400. They are stored with the card and returned to the recipient, so the
sender's choice is what the receiver sees.

## Fonts

The four faces are self-hosted (Cormorant Garamond, Great Vibes, Berkshire Swash and Caveat, all
SIL Open Font License) under `frontend/src/assets/fonts`, so the page never calls a font CDN and
the card renders the same offline.

The sender's choice is an enum, not a string that reaches CSS. The server stores
`CardFont.ELEGANT`-style values and rejects anything else with 400; the client maps those values to
fixed class names (`font-elegant`, `font-script`, …) that set a `--card-font` custom property. No
part of the choice is ever interpolated into a style attribute or a `font-family`, which keeps the
picker out of reach of CSS-injection attacks. A card saved before fonts existed simply renders in
Elegant.

Adding a font means adding a `CardFont` value, a `.font-*` class with its `@font-face`, an i18n
label and an entry in `CARD_FONTS` on the client.

## Languages

The interface, the card and the invitation email are available in English, Croatian and German.

- **Interface language** is a reader preference. The switcher in the header changes it immediately,
  stores it in `localStorage` under `evergreen.language`, and sets `<html lang>`; English is the
  default. It is per browser, not per account.
- **Card language** is chosen per card in the composer and defaults to the interface language. It
  decides the card's fixed wording ("Merry Christmas" → "Sretan Božić" → "Frohe Weihnachten"), the
  date format inside the card, and the language of the invitation email. The sender writes the
  message itself, so this is what the recipient reads.
- The two are independent on purpose: a Croatian sender can open an English page and send a German
  card to a German-speaking recipient.

Adding a language means adding `frontend/src/i18n/<code>.ts` (typed against `MessageKey`, so a
missing string fails the build), an entry in `LANGUAGES`, a `CardLanguage` value, and a
`CardEmailCopy` constant on the server.

Server-side validation and error messages are still English; the front end shows them verbatim.
Translating those would mean sending `Accept-Language` and localising messages in the API, which is
not done yet.

## The sleigh game

`/game` is a self-contained canvas game. No images, no sprite sheets, no game library: the
simulation in `src/game/engine.ts` is plain TypeScript with no DOM, and `src/game/render.ts` draws
everything with canvas paths in the site's palette.

- **Fly** with the arrow keys or W/S, or the buttons under the stage. **Drop a present** with space
  or the present button. `P` or `Escape` pauses; the game also pauses itself when the tab is hidden.
- **Good children** carry a golden star: 100 points per delivery, multiplied by 2, 3 or 4 for every
  third delivery in a row. A present that hits the snow resets the streak.
- **Bad children** carry a rock and throw it at the sleigh. A present spent on one costs 50 points,
  and a rock costs one of three hearts. Three hearts gone ends the run.
- The world speeds up and the bad children grow more common the longer you fly.

The score is deliberately **not persisted**: no API call, no `localStorage`, no account. The game
works signed out, and the HUD is plain DOM text so it stays crisp and localised while the canvas
below it is `aria-hidden`. `prefers-reduced-motion` turns off the shake, twinkle and idle bobbing.

The engine is free of DOM calls on purpose, so it can be driven headlessly: a script can step
`update(state, input, 1/60)` thousands of times and assert on score, hearts and phase without a
browser.

## Email delivery

Sealing a card also mails it to the recipient through [Lettr](https://lettr.com): the share link and
the access code, never the message itself, so the card stays sealed until the code is entered.

```
POST /api/cards  ->  POST {app.mail.base-url}/emails
                     Authorization: Bearer <api key>
                     Idempotency-Key: card-<id>
```

The response carries `emailStatus`, so the sender knows whether to forward the card by hand:

| Value | Meaning | What the UI shows |
| --- | --- | --- |
| `SENT` | The provider accepted the message. | "Emailed to …" |
| `FAILED` | Rejected, timed out, or unreachable. The card still exists and still opens. | "We could not email …" |
| `DISABLED` | No API key configured. | "Email delivery is not configured." |

A mail failure never loses a card. The row is committed before the provider is called, so a slow or
broken provider cannot roll back a card the sender has written. Whatever the client raises — a
rejected response, a timeout, or an unexpected client error — becomes `FAILED` rather than an
exception, so the response carrying the one-time code always reaches the sender. The link and code
stay on screen, so a failed send is recoverable by copying them.

To turn it on:

```bash
export LETTR_API_KEY=...                # dashboard -> API keys
export MAIL_FROM=cards@yourdomain.com   # must be on a verified domain
```

`MAIL_FROM` must sit on a domain verified in the Lettr dashboard. The DNS records it gives you —
SPF plus a DKIM key under a selector such as `scph1226._domainkey` — have to be published at your
DNS provider before live sending works, and the domain must be one you control that resolves
publicly. Reserved TLDs (`.test`, `.example`, `.invalid`) can never be verified, because no public
resolver will serve their records.

A sandbox key avoids all of that while you try the flow: Lettr redirects every message to the key
owner's own inbox and swaps in its pre-verified sender domain, so nothing can be mailed to a real
third party by accident.

**Testing locally.** Two settings involve "localhost" and they behave differently:

- `MAIL_FROM` is the envelope sender, and it has to be an address the provider can verify.
  `cards@localhost` is rejected with `400 sender domain could not be determined`, because there is
  no domain to check. With a sandbox key the sender domain is rewritten, so any valid-looking
  address works; with a live key you need a domain you control with SPF and DKIM published.
- `SHARE_BASE_URL` can stay `http://localhost:5173/card`. The link inside the email then points at
  your machine, so it only opens for a recipient on the same host. To send to someone elsewhere,
  expose the front end (tunnel or LAN address) and set `SHARE_BASE_URL` to that.

At startup the app logs the sender and endpoint it will use, and warns when `MAIL_FROM` sits on a
domain that no public resolver serves.

## Security model

**Sender authentication.** Passwords are hashed with BCrypt. Login issues a short-lived HS256 JWT
sent as `Authorization: Bearer …`. The API is stateless: no sessions, no cookies. Every card query is
scoped to the authenticated sender, and other senders' cards return `404` rather than `403` so card
ids cannot be probed.

CSRF protection is therefore switched off. The attack it defends against needs the browser to attach
a credential by itself — a cookie, cached Basic credentials or a client certificate. Here the only
credential is an `Authorization` header that a cross-origin page cannot set, CORS does not allow
credentials, and a forged form post arrives anonymous and gets `401`. `StatelessAuthTest` fails if a
cookie or a server-side session ever appears; turn CSRF back on at the same time.

**Recipient authorization.** Recipients have no account. A card is addressed by a 192-bit random
share token, and opening it also requires an 8-character access code (40 bits, drawn from an alphabet
without `0/O/1/I`). Only the code's BCrypt hash is stored, and the plaintext is returned exactly once
at creation. The code is submitted in a `POST` body, not a URL, so it stays out of browser history,
proxy logs and referrers. Senders can rotate the code at any time.

**Brute-force protection.** Five wrong codes per share token within ten minutes locks that card for
the rest of the window (`429`). Sign-in is throttled the same way, on two axes: five failures per
account and twenty per client address, both per ten minutes. Failures are recorded for unknown
accounts too, so a `429` does not reveal whether an email exists, and a successful sign-in clears the
account's counter. Card creation is capped at twenty per sender per ten minutes: every sealed card
sends mail from the verified domain, so an unlimited endpoint would let any new account use the app
as an open relay and spend that domain's reputation. That counter counts successes, not failures.
Tracking state is bounded to avoid memory growth.

**Information leakage.** Login failures return one generic message and still run a BCrypt comparison
against a decoy hash, so response timing does not reveal whether an account exists. Unexpected
exceptions are logged server-side and answered with a generic `500`; stack traces and Spring error
details are disabled.

**Email contents.** The invitation carries the link and the code, not the message, so the card
remains sealed in transit and at rest in the recipient's mailbox. Recipient names and sender names
are HTML-escaped before they enter the template. The provider's API key is read from the environment,
never logged, and never returned in an API response; it is trimmed on load, and a key that still
contains whitespace is ignored, because such a value cannot legally be sent as a header. Provider
error bodies are masked of the share link, the share token and the access code, then capped, before
they reach the log. Failures the client raises for other reasons are logged by exception type only,
since those messages can quote the offending header value.

**Input handling.** All request bodies are validated (email format, password length, bounded names
and messages). React renders card text as text, so messages cannot inject markup.

**No links.** Card messages, recipient names and sender names may not carry a web address: a card is
read by someone else, and a link in it is a phishing vector rather than decoration. The
`@NoLinks` constraint rejects a scheme (`https:`, `javascript:`, …), a `www.` host, a dotted IPv4
address, a punycode host, or any host followed by a port, path, query or fragment — whatever its
top-level domain. A bare host is rejected when its top-level domain is one of the listed generic or
country codes, and sees through the usual `evil[.]com` and `hxxp://` disguises.

The rule is a heuristic and is documented as one. It errs towards catching addresses, so a sentence
that literally reads like a domain (`Christmas.No snow`) is refused; it also lets a bare host with an
unlisted top-level domain through (`evil.so` on its own), because nothing in the text separates it
from prose. Add `evil.so/xmas` and the path rule catches it.

**Known trade-offs.**

- The JWT is stored in `localStorage`, which is simple but readable by any XSS on the origin. For a
  higher-assurance deployment, move to an `HttpOnly`, `SameSite` cookie and add CSRF protection.
- The attempt limiter is in-memory, so it is per instance. Use a shared store (Redis) when running
  multiple replicas.
- The sign-in throttle keys the address bucket on the socket address. Behind a reverse proxy, enable
  forwarded headers (`server.forward-headers-strategy=framework`) so it sees the client, and make
  sure the proxy overwrites any incoming `X-Forwarded-For` rather than appending to it.
- SQLite serializes writers and the pool holds a single connection, so throughput is bounded by
  database work. Fine for one instance; use Postgres when you need replicas or write concurrency.
- The schema is hand-written in `schema.sql`; Hibernate neither creates nor validates it. Its SQLite
  dialect declares identity columns as `integer` but validates them as `bigint`, so `ddl-auto:
  validate` rejects the dialect's own DDL. Adding a field means editing the entity and the script.
- Share links and codes are delivered by the sender out-of-band. Email delivery would be the natural
  next step, and should use a separate short-lived link rather than the raw code.
