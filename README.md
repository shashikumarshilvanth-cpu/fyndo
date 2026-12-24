# Fyndo

Fyndo is a community lost and found platform for Bidar, Karnataka. It includes a responsive React app, a Spring Boot REST API, PostgreSQL storage, and a configurable service that suggests possible matches between lost and found reports.

## Requirements

- Node.js 20.19+ or 22.12+ and npm
- Java 21+ and Maven 3.9+
- Docker Desktop (or a PostgreSQL 17 instance)

## Run locally

Start PostgreSQL from the project root:

```powershell
docker compose -f backend/compose.yaml up -d
```

Start the API in another terminal:

```powershell
cd backend
mvn spring-boot:run
```

The API applies Flyway migrations and seed data at startup. OpenAPI is at `http://localhost:8080/swagger-ui.html`; health is at `http://localhost:8080/actuator/health`.

Start the frontend in a third terminal:

```powershell
npm install
npm run dev
```

Use `http://localhost:5173` in the browser. The backend permits both `localhost:5173` and `127.0.0.1:5173` by default. If you customized `FRONTEND_ORIGIN`, provide both comma-separated origins, for example `$env:FRONTEND_ORIGIN='http://localhost:5173,http://127.0.0.1:5173'`.

The frontend uses `http://localhost:8080/api/v1` by default. Create a root `.env.local` with `VITE_API_BASE_URL=http://localhost:8080/api/v1` and `VITE_USE_DEMO_DATA=false` to require the backend instead of falling back to sample reports.

## Private matching and claims

- Lost and found reports are private to their owner and administrators. Browse/search and report details require authentication and return only the signed-in user's reports; item photos are protected the same way. Possible-match summaries are available only to the owner of the relevant lost report.
- `GET /api/v1/matches?page=&size=` returns persisted, paginated suggestions only to the owner of each lost report. The safe response has an approximate city/date, category, score and generic reasons; it never includes the found report ID, title, photo, description, exact location or finder.
- `DELETE /api/v1/matches/{matchId}` dismisses a possible match for its lost report owner.
- `POST /api/v1/matches/{matchId}/claims` submits an ownership claim. The finder can review it through `GET /api/v1/claims/incoming` and `PATCH /api/v1/claims/{claimId}/decision`.
- Approved claims unlock recovery details and private messages through `/api/v1/claims/{claimId}/recovery-details` and `/messages`. If the finder has added a phone number, it is shown only to the approved claimant. Either participant can mark the recovery complete.
- Found item image URLs use an access-controlled media endpoint. A possible match does not grant photo access; the finder’s approval does.
- `GET /api/v1/notifications`, `PATCH /api/v1/notifications/{id}/read`, and `PATCH /api/v1/notifications/read-all` provide private report, match, claim and status notifications.
- Dashboard data comes from authenticated report, match, claim and message APIs. Demo mode does not invent matches or conversations.

Matching is configured with `MATCHING_THRESHOLD`, `MATCHING_CANDIDATE_LIMIT`, and `MATCH_WEIGHT_CATEGORY`, `MATCH_WEIGHT_TITLE`, `MATCH_WEIGHT_COLOR`, `MATCH_WEIGHT_BRAND`, `MATCH_WEIGHT_DESCRIPTION`, `MATCH_WEIGHT_LOCATION`, `MATCH_WEIGHT_DATE`, `MATCH_WEIGHT_TIME`, and `MATCH_WEIGHT_CHARACTERISTICS`.

## Configuration

The backend reads `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `FRONTEND_ORIGIN`, `JWT_SECRET_BASE64`, `JWT_EXPIRATION`, `APP_BASE_URL`, and `STORAGE_LOCATION`. Defaults are for local development. Set a secure Base64 encoded JWT key of at least 32 bytes outside local development. Optional `ADMIN_EMAIL` and `ADMIN_PASSWORD` create an initial admin account; the password must be at least 12 characters.

The frontend accepts `VITE_API_BASE_URL` and `VITE_USE_DEMO_DATA`.

## Verify

```powershell
npm run build
cd backend
mvn test
```

Backend tests use an isolated H2 test database and cover API auth and report workflows, search, validation, ten match-scoring scenarios, private report and media access, owner-only matches, claims, approval, rejection, messages and recovery completion. They do not require Docker.

## Project structure

```text
src/
  api/             Axios client, DTO types and API services
  components/      Shared navigation, notifications, search and item cards
  pages/           Home, browse, report, auth, dashboard, details and matches
  store.tsx        API-backed app state with optional demo fallback
backend/
  src/main/java/   Spring Boot controller, service, repository, entity and security layers
  src/main/resources/db/migration/  PostgreSQL schema and seed data
  src/test/        H2-backed API and matching tests
  compose.yaml     Local PostgreSQL service
```
