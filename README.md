<<<<<<< HEAD
# Fyndo

Fyndo is a community lost and found platform for Bidar, Karnataka, with a city-aware API model for future expansion. The responsive React application keeps the existing frosted glass UI and now uses Spring Boot APIs for authentication, profiles, item reports, search, uploads and admin moderation.

## Requirements

- Node.js 20.19+ or 22.12+ and npm
- Java 21+ and Maven 3.9+
- Docker Desktop (or another PostgreSQL 17 instance) for the local database

## Run locally

Start PostgreSQL from the project root:

```powershell
docker compose -f backend/compose.yaml up -d
```

Start the API in a second terminal:

```powershell
cd backend
mvn spring-boot:run
```

The API applies the Flyway schema and seed data on startup. Browse the API documentation at `http://localhost:8080/swagger-ui.html` and health at `http://localhost:8080/actuator/health`.

Start the frontend in a third terminal:

```powershell
npm install
npm run dev
```

Vite runs at `http://localhost:5173`. The frontend uses `http://localhost:8080/api/v1` by default. Local development can fall back to sample reports if the API is unavailable. To require the API in development, set `VITE_USE_DEMO_DATA=false` in a root `.env.local` file. Production builds do not enable demo fallback unless `VITE_USE_DEMO_DATA=true` is set explicitly.

## Configuration

The backend reads `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `FRONTEND_ORIGIN`, `JWT_SECRET_BASE64`, `JWT_EXPIRATION`, `APP_BASE_URL`, and `STORAGE_LOCATION`. Defaults are for local development only. Set `JWT_SECRET_BASE64` to a secure Base64-encoded key of at least 32 bytes outside local development. Optional `ADMIN_EMAIL` and `ADMIN_PASSWORD` create an initial admin account at startup; the password must be at least 12 characters.

The frontend accepts `VITE_API_BASE_URL` and `VITE_USE_DEMO_DATA`.

## Verification

Run the frontend type check and production build:

```powershell
npm run build
```

Run backend API integration tests:

```powershell
cd backend
mvn test
```

Backend tests use an isolated H2 test database and cover registration/login, profile changes, validation, image upload, lost/found report CRUD, search, recovered and hidden report visibility, owner checks, and admin authorization. They do not require Docker.

## Project structure

```text
src/
  api/             Axios client, DTO types and API services
  components/      Shared navigation, footer, search and item cards
  pages/           Home, browse, reports, auth, dashboard and detail pages
  store.tsx        API-backed app state with optional demo fallback
backend/
  src/main/java/   Spring Boot controller, service, repository, entity, DTO and security layers
  src/main/resources/db/migration/  PostgreSQL schema and Bidar seed data
  src/test/        H2-backed API integration tests
  compose.yaml     Local PostgreSQL service
```

Profile, auth, item reports, browse search, uploaded images and admin report moderation use the API. Claims and messaging remain frontend demonstration flows for Phase 3; no private messaging or ownership-claim backend is included in this phase.
=======
# fyndo
lost-find-website
>>>>>>> f9ac56a0e6547d322df8e0497a30ebf9163bae3a
