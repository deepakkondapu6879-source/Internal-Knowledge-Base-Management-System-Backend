# Internal Knowledge Base Management System – Backend (Spring Boot)

REST API for an internal knowledge base. **Contributors** submit articles, **Admins** approve or reject them,
and every logged-in employee can read the **approved** ones.

**Tech stack:** Java 17 · Spring Boot 3.3 · Spring Security (JWT, role based access) · Spring Data JPA ·
H2 (default) / MySQL · Swagger UI (springdoc OpenAPI) · JUnit 5 + MockMvc

## Run it

Requirements: JDK 17+ and Maven 3.8+.

```bash
mvn spring-boot:run
```

* API: http://localhost:5000
* **Swagger UI: http://localhost:5000/swagger-ui.html**
* OpenAPI JSON: http://localhost:5000/v3/api-docs
* Health: http://localhost:5000/api/health

No database setup is needed: it starts with an in-memory H2 database and creates demo data.

### Use MySQL instead
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```
Defaults: `jdbc:mysql://localhost:3306/kb_db` (auto-created), user `root`, password `root`.
Override with the env vars `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

### Default accounts
| Role        | Email                | Password     |
|-------------|----------------------|--------------|
| ADMIN       | admin@kb.com         | Admin@123    |
| CONTRIBUTOR | contributor@kb.com   | Contrib@123  |

(Change with `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME`; disable demo data with `SEED_DEMO_DATA=false`.)

### Other environment variables
`PORT` (5000) · `JWT_SECRET` (min 32 chars – change in production) · `JWT_EXPIRATION_MS` (86400000) ·
`CLIENT_URL` (comma separated frontend origins, default `http://localhost:5173,http://localhost:3000`)

## Testing in Swagger
1. Open `/swagger-ui.html`, call **POST /api/auth/login** with the admin or contributor account.
2. Copy the `token` from the response, click **Authorize**, paste it, and click Authorize.
3. Call any endpoint.

## Endpoints
| Method | Path                          | Who                 | Description |
|--------|-------------------------------|---------------------|-------------|
| POST   | /api/auth/register            | public              | Sign up (always a CONTRIBUTOR) |
| POST   | /api/auth/login               | public              | Login, returns JWT |
| GET    | /api/auth/me                  | logged in           | Current user |
| POST   | /api/articles                 | CONTRIBUTOR         | Submit article (saved as PENDING) |
| GET    | /api/articles/mine            | CONTRIBUTOR         | My articles + status |
| PUT    | /api/articles/{id}            | CONTRIBUTOR (owner) | Edit & resubmit (approved = locked) |
| GET    | /api/articles/review?status=  | ADMIN               | PENDING (default) / APPROVED / REJECTED / ALL |
| PATCH  | /api/articles/{id}/approve    | ADMIN               | Approve & publish |
| PATCH  | /api/articles/{id}/reject     | ADMIN               | Reject, body `{"reason": "..."}` |
| GET    | /api/articles/published       | logged in           | Approved articles |
| GET    | /api/articles/{id}            | logged in           | One article (unapproved: author/admin only) |
| GET    | /api/health                   | public              | Health check |

Errors are always `{"message": "..."}` with 400 / 401 / 403 / 404 / 409.

## Business rules
* Public registration can never create an admin – the first admin comes from configuration.
* New articles are always `PENDING`; the client cannot set the status.
* Unapproved articles are hidden (404) from everyone except the author and admins.
* An article can be reviewed only once; approved articles cannot be edited.
* Editing a rejected/pending article sends it back to the review queue.

## Tests
```bash
mvn test
```

## Project structure
```
src/main/java/com/kb
├── config       SecurityConfig, OpenApiConfig, DataInitializer
├── security     JwtService, JwtAuthFilter
├── controller   AuthController, ArticleController, HealthController
├── service      AuthService, ArticleService
├── repository   UserRepository, ArticleRepository
├── model        User, Article, Role, ArticleStatus
├── dto          request / response records
└── exception    ApiException, GlobalExceptionHandler
```
