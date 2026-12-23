# Fyndo API

Spring Boot 3 REST API for the Fyndo React frontend. Java compilation targets 21.

## Start PostgreSQL and API

From the repository root:

```powershell
docker compose -f backend/compose.yaml up -d
```

Then from `backend/`:

```powershell
mvn spring-boot:run
```

Flyway creates the PostgreSQL tables and seeds item categories, Bidar and starter locations. Local connection defaults are database `fyndo`, username `fyndo`, password `fyndo_local_dev`, host `localhost:5433` (mapped to port 5432 inside the container).

OpenAPI UI: `http://localhost:8080/swagger-ui.html`  
OpenAPI JSON: `http://localhost:8080/v3/api-docs`  
Health: `http://localhost:8080/actuator/health`

## Environment variables

| Variable | Local default | Purpose |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | HTTP port |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5433/fyndo` | JDBC URL |
| `DATABASE_USERNAME` | `fyndo` | Database login |
| `DATABASE_PASSWORD` | `fyndo_local_dev` | Local database password |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | Allowed CORS origin |
| `JWT_SECRET_BASE64` | Development-only key in `application.yml` | Base64 key, 32 bytes minimum |
| `JWT_EXPIRATION` | `PT30M` | Access token lifetime |
| `APP_BASE_URL` | `http://localhost:8080` | Public URL for uploaded images |
| `STORAGE_LOCATION` | `./storage` | Local image storage directory |
| `ADMIN_EMAIL` | unset | Optional initial admin email |
| `ADMIN_PASSWORD` | unset | Optional initial admin password (12+ chars) |
| `ADMIN_NAME` | `Fyndo Admin` | Optional initial admin display name |

For a local admin account, set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in the environment before starting the API. Never use the local JWT key or database password in a deployed environment.

## API surface

- `POST /api/v1/auth/register`, `POST /api/v1/auth/login`
- `GET/PATCH /api/v1/users/me`
- `GET /api/v1/catalog/categories`, `/cities`, `/locations`
- `GET /api/v1/reports` and `GET /api/v1/reports/{id}` for unified public search/details
- `POST/GET/GET mine/GET by id/PUT/PATCH status/DELETE /api/v1/lost-items`
- The same report routes under `/api/v1/found-items`
- `POST /api/v1/uploads` (authenticated multipart field `file`; JPG, PNG or WEBP, 8 MB maximum)
- `GET /api/v1/admin/reports`, `PATCH /api/v1/admin/reports/{id}/status` (ADMIN role)

Search supports `q`, `kind`, `category`, `city`, `location`, `from`, `to`, `status`, `includeRecovered`, `page`, `size`, `sort` and `direction` where relevant. User report changes are scoped to the report owner; admins can moderate reports.

## Tests

```powershell
mvn test
```

Tests use H2 with an isolated test profile and MockMvc. Local uploaded test files are written under `target/test-storage`.
