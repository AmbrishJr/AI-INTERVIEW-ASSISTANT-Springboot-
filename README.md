# AICoach — Spring Boot Backend

Java 21 + Spring Boot drop-in replacement for the Node/Express backend of **AICoach – AI Interview Assistant**.  
It preserves the exact `/api/**` contract, session-cookie authentication, BCrypt `$2b$10$` compatibility, error shapes, and port (`3000`) so the React frontend works without any changes, while adding Flyway-managed PostgreSQL persistence for interview session history.

---

## Architecture

```mermaid
flowchart LR
    Client["React SPA (port 5000)"] -->|"Vite proxy /api"| Filters["RequestLoggingFilter -> RequestSizeLimitFilter (128 KB)"]
    Filters --> Security["Spring Security FilterChain (CORS, JSESSIONID, Auth)"]
    Security --> Controllers["REST Controllers (Auth, Chat, News, Analytics, AiInsights, Sessions, Product)"]
    Controllers --> Services["Services (User, Chat, News, NewsSummary, Analytics, AiInsights, Session)"]
    Services --> DB[("PostgreSQL / H2 via JPA + Flyway")]
    Services --> Groq["Groq OpenAI-compatible API (RestClient)"]
    Services --> Feeds["Hacker News + Reddit (CompletableFuture + Caffeine Cache)"]
```

---

## Tech Stack

- **Java 21 (LTS)**, Maven (`./mvnw` wrapper), no Lombok (Java `record`s for DTOs, constructor injection only)
- **Spring Boot 3.4.5**: Web, Security, Data JPA (Hibernate), Bean Validation, Cache, Actuator (`/actuator/health`)
- **Database**: PostgreSQL (production), H2 in PostgreSQL mode (local dev fallback & tests), **Flyway** migrations (`V1__create_users.sql`, `V2__create_interview_sessions.sql`)
- **Caching**: Caffeine (`techNews` 5-minute TTL) + SHA-256-keyed 5-minute cache for `/api/ai/insights`
- **AI**: Groq `/openai/v1/chat/completions` via `RestClient` (`openai/gpt-oss-20b`, `reasoning_effort: "low"`, 20s timeout, 1 retry)
- **Testing**: JUnit 5, Spring Boot Test, MockMvc, `@DataJpaTest` (100% offline, zero real Groq/network calls)

---

## Running Locally

### 1. Without PostgreSQL (`dev` profile, H2 in-memory)
```bash
./mvnw spring-boot:run
```
Starts on `http://localhost:3000`. Logs a warning that users are kept in memory and lost on restart.

### 2. With PostgreSQL
Using a Node-style `DATABASE_URL` (automatically translated to `jdbc:postgresql://...` by `EnvironmentVariablePostProcessor`):
```bash
DATABASE_URL=postgresql://aicoach:secret@localhost:5432/aicoach \
GROQ_API_KEY=your_groq_key \
./mvnw spring-boot:run
```
Or using standard Spring properties (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).

### 3. With Docker Compose (App + PostgreSQL 16)
```bash
GROQ_API_KEY=your_groq_key docker compose up --build
```

### 4. Pointing the React Frontend at This Backend
In the frontend repo root, Vite already proxies `/api` to `http://localhost:3000`:
```bash
npm run dev:client
```
Open `http://localhost:5000` — login, register, AI coach chat, news, and analytics all talk directly to Spring Boot.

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
| `CORS_ORIGINS` | `http://localhost:5000,http://localhost:5001` | Comma-separated allowed origins with credentials |
| `TRUST_PROXY` | `0` | Set to `1` to enable `server.forward-headers-strategy=native` behind an HTTPS reverse proxy |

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
