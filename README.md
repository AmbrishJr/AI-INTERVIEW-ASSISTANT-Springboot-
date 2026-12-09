# AICoach — Java Full-Stack Version

Java 17 + Spring Boot backend with the React/Vite frontend in the same project. It preserves the exact `/api/**` contract, session-cookie authentication, BCrypt `$2b$10$` compatibility, error shapes, and port (`3000`) of the Node/Express version, while adding Flyway-managed PostgreSQL persistence for interview session history.

The SPA can run through Vite during development, or be packaged into the Spring Boot jar for a single deployable artifact at `http://localhost:3000`.

---

## Architecture

```mermaid
flowchart LR
    Client["React SPA (Vite dev :5173 / jar :3000)"] -->|"/api"| Filters["RequestLoggingFilter -> RequestSizeLimitFilter (128 KB)"]
    Filters --> Security["Spring Security FilterChain (CORS, JSESSIONID, Auth)"]
    Security --> Controllers["REST Controllers (Auth, Chat, News, Analytics, AiInsights, Sessions, Product)"]
    Controllers --> Services["Services (User, Chat, News, NewsSummary, Analytics, AiInsights, Session)"]
    Services --> DB[("PostgreSQL / H2 via JPA + Flyway")]
    Services --> Groq["Groq OpenAI-compatible API (RestClient)"]
    Services --> Feeds["Hacker News + Reddit (CompletableFuture + Caffeine Cache)"]
```

---

## Tech Stack

- **Frontend**: React 19, TypeScript, Vite 7, Tailwind CSS 4, wouter, TanStack Query, Recharts, Radix UI
- **Java 17 (LTS)**, Maven (`./mvnw` wrapper), no Lombok (Java `record`s for DTOs, constructor injection only)

- **Spring Boot 3.4.5**: Web, Security, Data JPA (Hibernate), Bean Validation, Cache, Actuator (`/actuator/health`)
- **Database**: PostgreSQL (production), H2 in PostgreSQL mode (local dev fallback & tests), **Flyway** migrations (`V1__create_users.sql`, `V2__create_interview_sessions.sql`)
- **Caching**: Caffeine (`techNews` 5-minute TTL) + SHA-256-keyed 5-minute cache for `/api/ai/insights`
- **AI**: Groq `/openai/v1/chat/completions` via `RestClient` (`openai/gpt-oss-20b`, `reasoning_effort: "low"`, 20s timeout, 1 retry)
- **Testing**: JUnit 5, Spring Boot Test, MockMvc, `@DataJpaTest`; Node `--test` for frontend unit tests; Playwright for browser e2e (100% offline, zero real Groq/network calls)

---

## Prerequisites

- **Java 17+** (`java -version` must report 17 or newer). On macOS with Homebrew:
  ```bash
  brew install openjdk@17
  export JAVA_HOME=/opt/homebrew/opt/openjdk@17
  ```
  If your default `java` is older, use `npm run dev:backend` — it finds a supported JDK automatically. The Maven build also fails with a clear "Java 17+ is required" message instead of a class-version error.
- **Node.js 20.19+ / 22+** and npm

---

## Running Locally

### 1. Development (H2 in-memory + Vite hot reload)

Install frontend dependencies once:
```bash
npm install
```

Terminal 1 — backend on `http://localhost:3000` (H2 in-memory):
```bash
npm run dev:backend
```
This is equivalent to `./mvnw spring-boot:run` but automatically selects a supported JDK. If you prefer Maven directly:
```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./mvnw spring-boot:run
```
Logs a warning that users are kept in memory and lost on restart.

Terminal 2 — frontend on `http://localhost:5173`, proxying `/api` to port 3000:
```bash
npm run dev:client
```

Open `http://localhost:5173` — login, register, AI coach chat, news, analytics, and sessions all talk to Spring Boot.

### 2. Development with PostgreSQL

Using a Node-style `DATABASE_URL` (automatically translated to `jdbc:postgresql://...` by `EnvironmentVariablePostProcessor`):
```bash
DATABASE_URL=postgresql://aicoach:secret@localhost:5432/aicoach \
GROQ_API_KEY=your_groq_key \
JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./mvnw spring-boot:run
```
Or use standard Spring properties (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).

### 3. Production single jar (frontend packaged inside Spring Boot)

```bash
npm install
npm run build
./mvnw clean package
java -jar target/ai-interview-assistant-0.1.0-SNAPSHOT.jar
```

Open `http://localhost:3000`. The Maven build copies `dist/public` into `target/classes/static`, so the UI, static assets, and `/api/**` are all served from the same process. Set `SPRING_PROFILES_ACTIVE=prod` together with a PostgreSQL `DATABASE_URL` (the `prod` profile rejects non-PostgreSQL datasources).

### 4. With Docker Compose (App + PostgreSQL 16)

```bash
GROQ_API_KEY=your_groq_key docker compose up --build
```

The image builds the frontend in a Node stage, packages it into the Spring Boot jar, and serves everything on port `3000`.

---

## Tests

```bash
./mvnw clean verify          # Java integration + unit tests (21 tests, no network)
npm run check                # TypeScript type check
npm test                     # frontend unit tests
npx playwright install chromium   # once per machine, then:
npm run test:e2e             # Playwright e2e (starts Spring Boot + Vite on ports 3101/3100)
```

The e2e suite is fully offline: it uses the `dev` H2 profile, an empty `GROQ_API_KEY` (AI features deliberately return `503`), and a dedicated backend port so it never collides with a running dev server.

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `PORT` | `3000` | HTTP port |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` (H2 fallback unless DB configured), `test`, or `prod` (PostgreSQL + `Secure` cookies) |
| `DATABASE_URL` | *(empty)* | Node-style `postgresql://user:pass@host:5432/db` (auto-converted to JDBC) |
| `SPRING_DATASOURCE_URL` | *(H2 in dev)* | Explicit JDBC URL (overrides `DATABASE_URL`) |
| `SPRING_DATASOURCE_USERNAME` | `sa` (dev) | DB username |
| `SPRING_DATASOURCE_PASSWORD` | *(empty)* | DB password |
| `GROQ_API_KEY` | *(empty)* | Groq API key; if missing, AI endpoints return `503` |
| `GROQ_MODEL` | `openai/gpt-oss-20b` | Groq model name |
| `CORS_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173,http://localhost:5000,http://localhost:5001` | Comma-separated allowed origins with credentials |
| `TRUST_PROXY` | `0` | Set to `1` to enable `server.forward-headers-strategy=native` behind an HTTPS reverse proxy |
| `VITE_API_TARGET` | `http://localhost:3000` | Vite dev-server proxy target for `/api` (frontend only) |

> **Note on `SESSION_SECRET`:** Unlike Express (`express-session` signing cookies client-side), Spring Boot stores session state server-side in `HttpSession` and sends only an opaque random `JSESSIONID` token, so `SESSION_SECRET` is not needed.

---

## API Endpoints

| Method & Path | Auth | Description |
|---|---|---|
| `POST /api/register` | Public | Register user (trims username 1–80, password 6 chars to 72 UTF-8 bytes, BCrypt 10, returns `201`) |
| `POST /api/login` | Public | Authenticate, rotate session ID, set `JSESSIONID` (`HttpOnly`, `SameSite=Lax`), returns `200` |
| `POST /api/logout` | Public | Invalidate session and expire cookie |
| `GET /api/me` | Session | Returns current user `{id, username}` or `401` |
| `GET /api/protected` | Session | Protected route check |
| `POST /api/chat` | Public | AI Interview Coach chat (`503` if `GROQ_API_KEY` unset) |
| `GET /api/news` | Public | Parallel HN + Reddit tech news with 5-min Caffeine cache, filter, sort, pagination |
| `POST /api/news/summarize` | Public | AI news summarization with structured fallback |
| `POST /api/analytics/insights` | Session | Authenticated AI analytics insights (`401` before `503`, `502` on invalid AI output) |
| `POST /api/analytics/explain` | Session | Authenticated AI chart explanation (`502` on invalid AI output) |
| `POST /api/ai/insights` | Public | Per-type AI insights with 5-min SHA-256 cache and fallback |
| `GET /api/product/pulse` | Public | Returns `{kpis: null, insights: [], source: "unavailable", lastUpdated: null}` |
| `POST /api/sessions` | Session | Upsert interview session (no notes stored) |
| `GET /api/sessions` | Session | List recent sessions for current user (`limit` 1–100) |
| `GET /api/sessions/summary` | Session | SQL-aggregated metrics for `24h\|7d\|30d\|90d` |
| `GET /actuator/health` | Public | Health check (`{"status":"UP"}`) |

---

## Design Decisions

- **Session cookies vs JWT:** Preserves the exact Express session-cookie contract (`credentials: "include"`, server-side invalidation on `/api/logout`, `HttpOnly` + `SameSite=Lax` + session fixation rotation via `ChangeSessionIdAuthenticationStrategy`).
- **Flyway + `ddl-auto=validate`:** Flyway owns schema evolution (`V1__create_users.sql`, `V2__create_interview_sessions.sql`) with `baselineOnMigrate=true` so existing PostgreSQL databases can be adopted safely; Hibernate only validates that entities match the schema.
- **Groq via `RestClient`:** `openai/gpt-oss-20b` requires `reasoning_effort: "low"` so internal reasoning does not exhaust `max_tokens`. Because Spring AI's `OpenAiChatOptions` does not pass this field for Groq's model, a thin `RestClient` call to `/openai/v1/chat/completions` sends it explicitly with a 20s timeout and 1 retry.
- **Caching:** Caffeine (`@Cacheable`) provides bounded, TTL-evicted caching for `/api/news` without manual cleanup threads; `/api/ai/insights` uses a 5-minute TTL map keyed by the SHA-256 hash of the serialized request.
- **Error Contract:** All `/api/**` errors return JSON (`{"message": "..."}`), validation errors return `400` with `errors: [{message, path}]`, unknown routes return `404`, payloads > 128 KB return `413`, and unauthenticated calls return `401` JSON rather than HTML redirects.
