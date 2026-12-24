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

Flyway creates and updates the PostgreSQL tables and seeds categories, Bidar and starter locations. Local defaults are database `fyndo`, username `fyndo`, password `fyndo_local_dev`, host `localhost:5433`.

OpenAPI UI: `http://localhost:8080/swagger-ui.html`  
OpenAPI JSON: `http://localhost:8080/v3/api-docs`  
Health: `http://localhost:8080/actuator/health`

## Environment variables

| Variable | Local default | Purpose |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | HTTP port |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5433/fyndo` | JDBC URL |
| `DATABASE_USERNAME` | `fyndo` | Database login |
| `DATABASE_PASSWORD` | `fyndo_local_dev` | Database password |
| `FRONTEND_ORIGIN` | `http://localhost:5173,http://127.0.0.1:5173` | Allowed frontend origins |
| `JWT_SECRET_BASE64` | Development-only key in `application.yml` | Base64 key, 32 bytes minimum |
| `JWT_EXPIRATION` | `PT30M` | Access token lifetime |
| `APP_BASE_URL` | `http://localhost:8080` | Public URL for uploaded images |
| `STORAGE_LOCATION` | `./storage` | Local image storage directory |
| `MATCHING_THRESHOLD` | `65` | Minimum match score from 0–100 |
| `MATCHING_CANDIDATE_LIMIT` | `500` | Maximum opposite-kind reports checked per search |
| `MATCH_WEIGHT_CATEGORY` | `0.15` | Category score weight |
| `MATCH_WEIGHT_TITLE` | `0.10` | Item name score weight |
| `MATCH_WEIGHT_COLOR` | `0.10` | Color score weight |
| `MATCH_WEIGHT_BRAND` | `0.10` | Brand score weight |
| `MATCH_WEIGHT_DESCRIPTION` | `0.15` | Description score weight |
| `MATCH_WEIGHT_LOCATION` | `0.15` | Location score weight |
| `MATCH_WEIGHT_DATE` | `0.10` | Report date score weight |
| `MATCH_WEIGHT_TIME` | `0.05` | Approximate time score weight |
| `MATCH_WEIGHT_CHARACTERISTICS` | `0.10` | Distinctive characteristics score weight |

By default the API accepts both `http://localhost:5173` and `http://127.0.0.1:5173`. If you set `FRONTEND_ORIGIN`, include each dev origin as a comma-separated value. This matters because browsers treat `localhost` and `127.0.0.1` as different origins.

Optional `ADMIN_EMAIL` and `ADMIN_PASSWORD` create an initial admin account at startup. The password must be 12+ characters. Never use local database or JWT credentials in a deployed environment.

## API surface

- `POST /api/v1/auth/register`, `POST /api/v1/auth/login`
- `GET/PATCH /api/v1/users/me`
- `GET /api/v1/catalog/categories`, `/cities`, `/locations`
- `GET /api/v1/reports` and `GET /api/v1/reports/{id}` for authenticated, owner-only search/details across that user's reports
- `POST/GET/GET mine/GET by id/PUT/PATCH status/DELETE /api/v1/lost-items`
- The same report routes under `/api/v1/found-items`
- `POST /api/v1/uploads` (authenticated multipart field `file`; JPG, PNG or WEBP, 8 MB maximum)
- `GET /api/v1/matches?page=&size=` (authenticated, owner-only safe suggestions); `DELETE /api/v1/matches/{matchId}` dismisses a suggestion
- `POST /api/v1/matches/{matchId}/claims`, `GET /api/v1/claims/mine`, `GET /api/v1/claims/incoming`, and `PATCH /api/v1/claims/{claimId}/decision`
- `GET /api/v1/claims/{claimId}/recovery-details`, `GET/POST /api/v1/claims/{claimId}/messages`, and `PATCH /api/v1/claims/{claimId}/complete` (approved claim participants only)
- `GET /api/v1/media/{fileName}` (report owners and administrators; approved claimants can access found photos)
- `GET /api/v1/notifications?page=&size=`, `PATCH /api/v1/notifications/{id}/read`, `PATCH /api/v1/notifications/read-all`
- `GET /api/v1/admin/reports`, `PATCH /api/v1/admin/reports/{id}/status` (ADMIN role)

Report search supports `q`, `kind`, `category`, `city`, `location`, `from`, `to`, `status`, `includeRecovered`, `page`, `size`, `sort`, and `direction`. Search is case-insensitive and supports partial terms in report titles, descriptions, identifying details, categories, cities and locations. Search results, report details and report photos are private to the report owner and administrators. Possible-match responses are available only to the owner of the lost report; they expose a 0–100 confidence score and safe summary, never the found report itself, and do not prove ownership. The finder controls whether a claim is approved, which unlocks recovery details and private messages; the finder's optional phone number is included only after approval.

## Tests

```powershell
mvn test
```

Tests use H2 and MockMvc under an isolated test profile. They cover ten scoring cases, private found-report and image access, match visibility, ownership checks, claims, approval/rejection, messages and completion. Local uploaded test files are written under `target/test-storage`.
