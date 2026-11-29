# ShiftSwap

A backend for a restaurant where employees swap shifts through an exchange, with an AI assistant that can use the app.

## Problem

The manager of a restaurant plans the shifts, but employees often need to give one away. Swapping by group chat is
chaotic: two people say "I'll take it" and nobody knows who actually works. ShiftSwap lets an employee put a shift on an
exchange, lets a colleague take it, and guarantees that only one person can take it.

## Tech stack

- Java 25, Spring Boot 4, Maven (`mvnw`)
- PostgreSQL 17 + Flyway, Redis 7
- Spring Security with JWT (jjwt), Bucket4j
- JobRunr, Cloudflare R2 (AWS SDK S3)
- Spring AI: Google GenAI (Gemini) and MCP server
- springdoc-openapi
- JUnit 5, Mockito
- Docker, GitHub Actions, GHCR, Coolify

## What each mechanism gives the app

- **ORM (JPA/Hibernate)** – entities map to tables, so the code works with objects instead of SQL strings.
- **Flyway** – the database schema is versioned in `db/migration` and created the same way on every machine.
- **Indexing** – the index on `shifts (employee_id, starts_at)` keeps "my shifts" fast as the table grows.
- **Optimistic locking** – two employees taking the same shift at once: one succeeds, the other gets `409` instead
  of silently overwriting.
- **JOIN FETCH (N+1)** – the weekly schedule loads in one query instead of one query per shift.
- **DTO** – entities never leave the app; the API returns records with exactly the fields the client needs.
- **Global error handler** – every error has the same JSON shape and the right status code, without stack traces.
- **JWT** – stateless authentication: the server does not keep sessions.
- **Refresh token** – the access token lives only 15 minutes; the refresh token (7 days) gets a new pair without
  logging in again.
- **BCrypt** – passwords are stored as slow, salted hashes.
- **HttpOnly cookies** – JavaScript cannot read the tokens, so XSS cannot steal them; `SameSite=Strict` protects
  against CSRF.
- **RBAC** – only the `MANAGER` role can create shifts and order reports.
- **Rate limiting** – 5 login attempts per minute per IP slow down password guessing (`429`).
- **Pagination** – the exchange returns offers page by page instead of the whole table.
- **OWASP** – BCrypt, HttpOnly + SameSite cookies, `@Valid` on every request, parameterised queries only, no stack
  traces in errors, CORS limited to one origin, login rate limiting, RBAC, secrets only in environment variables and a
  dependency scan in CI.
- **OpenAPI** – Swagger UI documents and lets you try every endpoint.
- **Redis cache** – the schedule is read from Redis for 10 minutes and evicted on every change.
- **Background job (JobRunr)** – the monthly hours report is generated in the background, so the request returns
  `202` immediately.
- **Cloudflare R2** – reports are stored as CSV files and downloaded through a presigned link valid for 10 minutes.
- **Structured output** – an employee writes availability in plain text and the LLM turns it into typed slots.
- **LLM timeout** – if Gemini does not answer in 30 s, the API returns `503` instead of hanging.
- **MCP tools, resource and prompt** – an AI assistant can read shifts and use the exchange with the user's token.
- **Unit tests** – business rules are checked without starting Spring.
- **Concurrency test** – 10 threads take the same offer and exactly one succeeds.

## Running locally

Requirements: JDK 25 and Docker.

1. Copy `.env.example` to `.env` and fill in `JWT_SECRET` (at least 32 characters), `MANAGER_PASSWORD`, the R2 keys
   and `GEMINI_API_KEY`.
2. Start the database and Redis:
   ```
   docker compose up -d postgres redis
   ```
3. Run `ShiftSwapApplication` from IntelliJ with the variables from `.env` (for example with the EnvFile plugin).

The app listens on `http://localhost:8080`. On first start `ManagerInitializer` creates the manager account from
`MANAGER_EMAIL` and `MANAGER_PASSWORD`.

## API

Swagger UI: `http://localhost:8080/swagger-ui.html`

Log in with `POST /api/auth/login`; the tokens come back as cookies.

## MCP

The MCP endpoint is `http://localhost:8080/mcp` (streamable HTTP). It is protected by the same JWT as the REST API,
sent in the `Authorization: Bearer <token>` header.

1. Log in with `POST /api/auth/login` and copy the value of the `access_token` cookie.
2. Add the server to your MCP client, for example in Claude Code:
   ```
   claude mcp add --transport http shiftswap http://localhost:8080/mcp --header "Authorization: Bearer <token>"
   ```

The token is valid for 15 minutes. Tools: `getMyShifts`, `findCoverCandidates`, `offerShift`, `getOpenOffers`,
`takeOffer`. Resource: `shiftswap://shifts/upcoming-week`. Prompt: `find-cover` (argument `shiftId`).

## Tests

Some tests start Spring and need Postgres and Redis running:

```
docker compose up -d postgres redis
./mvnw verify
```

## Deployment

### How the pipeline works

`.github/workflows/ci.yml` runs on every push and pull request to `main`:

| Job               | When                         | What it does                                                                                      |
|-------------------|------------------------------|---------------------------------------------------------------------------------------------------|
| `build-and-test`  | always                       | `./mvnw -B verify` against Postgres and Redis services, then uploads the jar as artifact `app-jar` |
| `dependency-scan` | always                       | Trivy scans the dependencies and fails on `CRITICAL` or `HIGH` vulnerabilities                     |
| `docker`          | push to `main`, after 1 and 2 | packs the tested jar into an image and pushes `ghcr.io/kubapadlo/shiftswap:<sha>` and `:latest`  |
| `deploy`          | after `docker`               | sets `IMAGE_TAG=<sha>` in Coolify, triggers a deploy and waits until the new version answers      |

The image is never built from source a second time: the jar that passed the tests is the jar that runs in
production. Production always runs an exact commit (`IMAGE_TAG`), never `latest`.

The smoke test polls `/actuator/info` and `/actuator/health` every 10 s for up to 5 minutes. It passes only when
`app.commit` equals the commit that was just built and health is `UP`, so an old container that is still running does
not count as a successful deploy.

### One-time setup

#### 1. GitHub Container Registry

After the first push to `main` the `docker` job creates the package `ghcr.io/kubapadlo/shiftswap`. By default it is
private. Choose one:

- **Make it public** (simplest): GitHub → your profile → *Packages* → `shiftswap` → *Package settings* → *Change
  visibility* → *Public*.
- **Keep it private**: create a classic personal access token with only the `read:packages` scope and log in on the
  Coolify server once:
  ```
  docker login ghcr.io -u kubapadlo
  ```
  (paste the token as the password).

The first `deploy` run fails until Coolify is configured – that is expected.

#### 2. Coolify application

1. *Projects* → *New* → *Resource* → *Public/Private Repository* → this repository, branch `main`.
2. *Build Pack*: **Docker Compose**, file `/docker-compose.yml`.
3. Turn **Auto Deploy off** (*Advanced* tab). GitHub Actions decides when to deploy; otherwise every push would deploy
   twice and before the image exists.
4. Set the domain of the `app` service to `https://<your-domain>:8080`. The `:8080` tells Coolify which container port
   to route to; the public URL stays on 443. `expose: 8080` in the compose file tells Coolify the port is used, so it
   does not warn about an unrecognized port. Do not publish ports for `app`.
5. *Environment Variables* – Coolify lists every `${...}` from the compose file. Fill in:

   | Variable               | Value                                                       |
   |------------------------|-------------------------------------------------------------|
   | `DB_USERNAME`          | `shiftswap`                                                 |
   | `DB_PASSWORD`          | a long random password                                      |
   | `JWT_SECRET`           | a random string of at least 32 characters                   |
   | `COOKIE_SECURE`        | `true`                                                      |
   | `CORS_ALLOWED_ORIGIN`  | the origin of the frontend, e.g. `https://app.example.com`  |
   | `MANAGER_EMAIL`        | the manager's e-mail                                        |
   | `MANAGER_PASSWORD`     | the manager's password                                      |
   | `R2_ENDPOINT`          | `https://<account-id>.r2.cloudflarestorage.com`             |
   | `R2_ACCESS_KEY_ID`     | R2 API token key id                                         |
   | `R2_SECRET_ACCESS_KEY` | R2 API token secret                                         |
   | `R2_BUCKET`            | `shiftswap`                                                 |
   | `GEMINI_API_KEY`       | Google AI Studio key                                        |
   | `GEMINI_MODEL`         | `gemini-3.6-flash`                                          |
   | `IMAGE_TAG`            | `latest` for now – the pipeline overwrites it on each deploy |

   `DB_URL` and `REDIS_HOST` are not needed: inside Docker the app reaches `postgres` and `redis` by service name.
   If `IMAGE_TAG` is not listed, add it by hand – the pipeline only updates an existing variable.
6. Copy the application **UUID** from the browser address bar
   (`.../project/<...>/environment/<...>/application/<uuid>`).
7. *Webhooks* tab → copy the **Deploy Webhook** URL (`https://<coolify>/api/v1/deploy?uuid=<uuid>&force=false`).

#### 3. Coolify API token

1. *Settings* → enable **API Access**.
2. *Keys & Tokens* → *API tokens* → create a token with the **write** and **deploy** permissions. Copy it – it is
   shown once.

#### 4. GitHub secrets and variables

Repository → *Settings* → *Secrets and variables* → *Actions*.

*Secrets* tab:

| Secret                | Value                                                        |
|-----------------------|--------------------------------------------------------------|
| `COOLIFY_API_URL`     | the Coolify address without a trailing slash, e.g. `https://coolify.example.com` |
| `COOLIFY_APP_UUID`    | the UUID from step 2.6                                       |
| `COOLIFY_TOKEN`       | the token from step 3                                        |
| `COOLIFY_WEBHOOK_URL` | the webhook URL from step 2.7                                |

*Variables* tab:

| Variable  | Value                                                 |
|-----------|-------------------------------------------------------|
| `APP_URL` | the public URL of the app, e.g. `https://shiftswap.example.com` |

`GITHUB_TOKEN` is provided by GitHub automatically; the `docker` job gets `packages: write` only for itself.

#### 5. Protect `main`

*Settings* → *Branches* → add a rule for `main`: require a pull request and require the `build-and-test` and
`dependency-scan` checks to pass. Every push to `main` goes to production, so nothing should land there untested.

#### 6. First deploy

Push to `main` (or re-run the workflow). In the `deploy` job you should see `Environment variable updated.`, then the
deploy response, then the smoke test passing. Check by hand:

```
curl https://<your-domain>/actuator/info
```

It should return `{"app":{"commit":"<sha of the last commit>"}}`.

### Rollback

1. GitHub → *Packages* → `shiftswap` → pick the SHA of the last good version.
2. Coolify → *Environment Variables* → set `IMAGE_TAG` to that SHA → *Redeploy*.

Nothing is rebuilt. Flyway does not undo migrations, so a rollback is safe only when the newer migration is backward
compatible with the old code (for example, it only adds a nullable column).
