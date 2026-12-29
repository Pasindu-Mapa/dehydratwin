# Week 1 Implementation Plan
## Setup, PostgreSQL Database & Spring Boot Auth / RBAC (`dehydratwin`)

| කොටස | විස්තරය |
| :--- | :--- |
| **සතිය** | Week 1 of 5 (Core MVP Foundation) |
| **ප්‍රධාන ඉලක්කය** | Repo Scaffold + Docker (PostgreSQL 16) + `db/init.sql` + Spring Boot Common Patterns + JWT & RBAC |
| **අදාළ SRS Requirements** | `FR-01` (Auth & RBAC), `NFR-01` (Security), `NFR-02` (DB Integrity), `NFR-04` (Error Contract & Correlation ID), `NFR-06` (Layering & OpenAPI), `NFR-07` (Docker) |
| **ඇස්තමේන්තුගත කාලය** | දින 7ක් (දිනකට ~පැය 1.5 – 2.5) |
| **ආශ්‍රිත ලේඛන** | [project plan.md](../2.ReadMe/project%20plan.md) · [SRS_and_Business_Report.md](../docs/SRS_and_Business_Report.md) |

---

## 1. Week 1 අවසානයේ අනිවාර්යයෙන් තිබිය යුතු දේ (Exit Criteria)

සතිය 1 අවසාන වන විට පහත දේවල් 100%ක් වැඩ කළ යුතුයි:
1. Clean folder structure එකක් සහ Git repository එකක් (`.env` commit නොවන විදිහට `.gitignore` සමඟ).
2. `docker-compose.yml` එකකින් **PostgreSQL 16** start වී `db/init.sql` හරහා **වගු 9 + demo seed data** (2 users, 2 machines, 3 foods) auto-create වීම.
3. Spring Boot 3.3.5 (`services/core-api`) app එක `ddl-auto: validate` mode එකෙන් **error නැතුව** boot වීම.
4. `ApiResponse<T>`, `ErrorResponse`, `BusinessException`, `GlobalExceptionHandler`, සහ `CorrelationIdFilter` වැඩ කිරීම.
5. `POST /api/v1/auth/login` මගින් valid JWT token එකක් ලැබීම සහ `POST /api/v1/auth/register` එක `OWNER_ADMIN` ට පමණක් allow වී (`OPERATOR` → `403 Forbidden`, unauthenticated → `401 Unauthorized`) enforce වීම.
6. Swagger UI (`/swagger-ui/index.html`) හරහා endpoints බැලීමට සහ test කිරීමට හැකි වීම.

> **Week 1 Scope Rule:** මේ සතියේ `React`, `FastAPI`, හෝ Batch/HACCP CRUD හදන්න එපා. Foundation එක පිරිසිදුව සහ bug-free තිබුණොත් Weeks 2–4 ඉතාම වේගවත් වෙනවා.

---

## 2. මුලින්ම Tool Versions Check කරගන්න (Prerequisites)

Windows PowerShell එකේ මේ commands ටික run කරලා තියෙන tools check කරගන්න:

```powershell
java -version       # Java 21 (Eclipse Temurin / OpenJDK 21)
mvn -version        # Maven 3.9+ (හෝ Spring Boot wrapper .\mvnw)
docker --version    # Docker Desktop running වෙලා තියෙන්න ඕන
git --version       # Git
```

*(API test කරන්න Postman / Thunder Client / Bruno හෝ Windows built-in `curl.exe` භාවිත කරන්න.)*

---

## 3. Week 1 අවසානයේ තිබිය යුතු Folder Structure එක

```text
dehydration-mvp/                        # Project root (ho current repo root)
├── .env                                # Local secrets (DO NOT commit!)
├── .env.example                        # Safe template (COMMIT this)
├── .gitignore
├── docker-compose.yml                  # Week 1: postgres service active
├── db/
│   └── init.sql                        # 9 tables + constraints + seed data
├── datasets/                           # Empty folder ready for Week 3
├── apps/
│   └── web/                            # Empty folder ready for Week 4
└── services/
    ├── ml-engine/                      # Empty folder ready for Week 3
    └── core-api/
        ├── pom.xml
        └── src/
            ├── main/
            │   ├── resources/
            │   │   └── application.yml
            │   └── java/com/dehydratwin/
            │       ├── DehydraTwinApplication.java
            │       ├── common/
            │       │   ├── ApiResponse.java
            │       │   ├── ErrorResponse.java
            │       │   ├── BusinessException.java
            │       │   ├── GlobalExceptionHandler.java
            │       │   └── CorrelationIdFilter.java
            │       ├── config/
            │       │   ├── CorsConfig.java
            │       │   ├── OpenApiConfig.java
            │       │   ├── SecurityConfig.java
            │       │   ├── JwtService.java
            │       │   └── JwtAuthenticationFilter.java
            │       └── auth/
            │           ├── Role.java
            │           ├── User.java
            │           ├── UserRepository.java
            │           ├── AuthController.java
            │           ├── AuthService.java
            │           └── dto/
            │               ├── LoginRequest.java
            │               ├── RegisterRequest.java
            │               ├── AuthResponse.java
            │               └── UserResponse.java
            └── test/java/com/dehydratwin/
                └── auth/
                    └── AuthServiceTest.java
```

---

## 4. Day-by-Day Implementation Plan (Days 1–7)

### Day 1 — Repo Scaffold, `.env.example` & Docker Compose (PostgreSQL 16)

**කරන්න ඕන දේවල්:**
1. ඉහත folder structure එක හදාගන්න (`db/`, `datasets/`, `apps/web/`, `services/core-api/`, `services/ml-engine/`).
2. `git init` කරලා `.gitignore` එකට `.env`, `target/`, `node_modules/`, `.venv/`, `__pycache__/`, `.idea/`, `*.log` එකතු කරන්න.
3. `.env.example` file එක හදලා `.env` කියලා copy කරගන්න (password/secret values `.env` එකේ විතරක් තියාගන්න):

```env
# PostgreSQL
POSTGRES_DB=dehydratwin
POSTGRES_USER=dehydra_user
POSTGRES_PASSWORD=change_me_local_dev_password
POSTGRES_PORT=5432

# Spring Boot JWT (HS256 requires at least 32 characters / 256 bits)
JWT_SECRET=replace_with_a_random_secret_key_at_least_32_chars_long
JWT_EXPIRATION_MS=86400000

# CORS (Vite dev server)
CORS_ALLOWED_ORIGINS=http://localhost:5173

# ML Engine (used starting Week 3)
ML_ENGINE_URL=http://localhost:8000
```

4. Root folder එකේ `docker-compose.yml` එක හදන්න (**Week 1 එකේදී `postgres` විතරක් active තියන්න** — Weeks 3–4 වලදී `ml-engine`, `core-api`, `web` එකතු කරනවා):

```yaml
services:
  postgres:
    image: postgres:16-alpine
    container_name: dehydratwin-postgres
    restart: unless-stopped
    environment:
      POSTGRES_DB: ${POSTGRES_DB}
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
    ports:
      - "${POSTGRES_PORT:-5432}:5432"
    volumes:
      - pg_data:/var/lib/postgresql/data
      - ./db/init.sql:/docker-entrypoint-initdb.d/init.sql:ro
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${POSTGRES_USER} -d ${POSTGRES_DB}"]
      interval: 5s
      timeout: 5s
      retries: 10

volumes:
  pg_data:
```

> **සටහන:** `db/init.sql` file එක Day 2 එකේ හදලා ඉවර වුණාම තමයි පළමු වතාවට `docker compose up -d` run කරන්න ඕන. (හිස් volume එකක් නම් විතරයි `init.sql` auto-run වෙන්නේ.)

**Day 1 Done නම්:** `git status` පිරිසිදුයි, `.env` ignored වෙලා තියෙනවා, `docker-compose.yml` ready.

---

### Day 2 — `db/init.sql` (වගු 9 + Constraints + Seed Data)

**Design Rules (Hibernate `ddl-auto: validate` pass වෙන්න වැදගත්!):**
- Primary keys සඳහා `BIGSERIAL PRIMARY KEY` → Java side එකේ `Long` + `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- Decimal values සඳහා `NUMERIC(10,4)` (හෝ `NUMERIC(12,2)`) → Java side එකේ `BigDecimal` (එතකොට float rounding bugs සහ validation mismatch එන්නේ නැහැ).
- JSON fields (`params_jsonb`, `schedule_jsonb`) සඳහා `JSONB` → Java side එකේ `@JdbcTypeCode(SqlTypes.JSON)` (Weeks 2–3 වලදී).
- Timestamps සඳහා `TIMESTAMPTZ NOT NULL DEFAULT NOW()` → Java side එකේ `Instant` හෝ `OffsetDateTime`.
- Business rules DB level එකෙත් guard කරන්න `CHECK` constraints දාන්න:
  1. `users.role IN ('OPERATOR', 'OWNER_ADMIN')`
  2. `machine_profiles`: `tray_count > 0`, `max_temp_c > 0`, `rated_power_kw > 0`, `electricity_rate_lkr_per_kwh >= 0`
  3. `food_profiles`: `target_aw_max > 0 AND target_aw_max < 1`, `max_safe_temp_c > 0`
  4. `food_batches.status IN ('PLANNED', 'DRYING', 'QA_CHECK', 'PASSED', 'HOLD', 'REJECTED')`, `batch_weight_kg > 0`
  5. `batch_ccp_logs`: `measured_aw > 0 AND measured_aw < 1`, `limit_aw > 0 AND limit_aw < 1`
  6. `corrective_actions.status IN ('SUBMITTED', 'APPROVED', 'REJECTED')`, `retest_aw IS NULL OR (retest_aw > 0 AND retest_aw < 1)`
- Useful indexes එකතු කරන්න: `food_batches(status)`, `drying_observations(batch_id, time_min)`, `batch_ccp_logs(batch_id)`, `audit_events(batch_id, created_at DESC)`, `audit_events(correlation_id)`.

**වගු 9 (Order of creation — FK dependencies අනුව):**
1. `users`
2. `machine_profiles`
3. `food_profiles`
4. `food_batches`
5. `drying_observations`
6. `kinetics_model_runs`
7. `batch_ccp_logs`
8. `corrective_actions`
9. `audit_events` (append-only — no UPDATE/DELETE API endpoints; `batch_id` nullable so system/auth events can also be logged!)

**Seed Data (Demo Accounts + Machines + Foods):**
- **Users (2):**
  - `admin@dehydratwin.local` (`OWNER_ADMIN`)
  - `operator@dehydratwin.local` (`OPERATOR`)
  - **වැදගත් (BCrypt Hash):** Fake hash string එකක් අතින් ලියන්න එපා! Day 5 හි Spring Boot `BCryptPasswordEncoder` (හෝ `python` `bcrypt` / online නැතුව local script එකකින්) real hash එකක් generate කරලා `db/init.sql` එකට දාන්න. *(Demo passwords `.env.example` / `README.md` වල "local demo only" කියලා සටහන් කරන්න.)*
- **Machine Profiles (2):**
  - `Cabinet Tray Dryer A` (`ELECTRIC_TRAY_DRYER`, 12 trays, `max_temp_c = 80`, `rated_power_kw = 2.5`, `electricity_rate_lkr_per_kwh = 45.00`)
  - `Heat-Pump Dryer B` (`HEAT_PUMP_DRYER`, 20 trays, `max_temp_c = 60`, `rated_power_kw = 1.8`, `electricity_rate_lkr_per_kwh = 45.00`)
- **Food Profiles (3 — Mendeley datasets වලට match වෙන්න!):**
  - `Ginger Slices` (`VEGETABLE_SPICE`, `target_aw_max = 0.60`, `max_safe_temp_c = 65`)
  - `Beetroot Slices` (`VEGETABLE`, `target_aw_max = 0.60`, `max_safe_temp_c = 65`)
  - `Oyster Mushroom` (`MUSHROOM`, `target_aw_max = 0.60`, `max_safe_temp_c = 60`)

**Verify Commands (PowerShell):**
```powershell
docker compose up -d
docker compose ps
docker exec -it dehydratwin-postgres psql -U dehydra_user -d dehydratwin -c "\dt"
docker exec -it dehydratwin-postgres psql -U dehydra_user -d dehydratwin -c "SELECT id, email, role FROM users;"
```

**Day 2 Done නම්:** PostgreSQL `healthy` වෙලා, වගු 9ම සහ seed rows (`2` machines, `3` foods, `2` users) පෙන්වනවා.

---

### Day 3 — Spring Boot 3.3.5 Project Setup (`services/core-api`)

**`pom.xml` Dependencies (Java 21, Spring Boot parent `3.3.5`):**
- `spring-boot-starter-web`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-security`
- `spring-boot-starter-validation`
- `org.postgresql:postgresql` (runtime)
- `org.springdoc:springdoc-openapi-starter-webmvc-ui` (`2.6.0`)
- `io.jsonwebtoken:jjwt-api` (`0.12.6`)
- `io.jsonwebtoken:jjwt-impl` (`0.12.6`, runtime)
- `io.jsonwebtoken:jjwt-jackson` (`0.12.6`, runtime)
- `spring-boot-starter-test` (test)
- `spring-security-test` (test)

*(Lombok optional — plain Java 21 `record` DTOs + explicit getters/setters භාවිත කරන එක interview/debugging වලදී තවත් පැහැදිලියි!)*

**`src/main/resources/application.yml` key settings:**
```yaml
server:
  port: 8080

spring:
  application:
    name: dehydratwin-core-api
  datasource:
    url: jdbc:postgresql://localhost:${POSTGRES_PORT:5432}/${POSTGRES_DB:dehydratwin}
    username: ${POSTGRES_USER:dehydra_user}
    password: ${POSTGRES_PASSWORD:change_me_local_dev_password}
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        format_sql: true

app:
  jwt:
    secret: ${JWT_SECRET:replace_with_a_random_secret_key_at_least_32_chars_long}
    expiration-ms: ${JWT_EXPIRATION_MS:86400000}
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}
```

> **Tip:** Local PowerShell session එකේ `.env` values load කරලා run කරන්න කැමති නම් `spring.config.import: optional:file:../../.env[.properties]` දාන්නත් පුළුවන් (නැත්නම් IntelliJ/VS Code EnvFile extension එක භාවිත කරන්න).

**Also create today:**
- `CorsConfig.java` — `allowedOrigins` read කරලා `GET, POST, PUT, PATCH, DELETE, OPTIONS` + `Authorization, Content-Type, X-Correlation-Id` allow කරන්න; `exposedHeaders` වලට `X-Correlation-Id` දාන්න.
- `OpenApiConfig.java` — Swagger UI එකේ **Bearer JWT Authorize button** එක පෙන්වන්න `SecurityScheme(type = HTTP, scheme = "bearer", bearerFormat = "JWT")` config කරන්න.

**Day 3 Done නම්:** `mvn spring-boot:run` run වෙලා error නැතුව start වෙනවා (`ddl-auto: validate` pass).

---

### Day 4 — Common Production Patterns (`common/` package)

Interview එකකදී වගේම real-world code quality එකටත් වැදගත්ම foundational classes 5:

1. **`ApiResponse<T>`** (Java `record` එකක් විදිහට clean):
   - Fields: `boolean success`, `String message`, `T data`, `String correlationId`, `Instant timestamp`
   - Helper factory: `ApiResponse.ok(message, data)`
2. **`ErrorResponse`**:
   - Fields: `boolean success` (`false`), `int status`, `String errorCode`, `String message`, `Map<String, String> fieldErrors`, `String correlationId`, `Instant timestamp`
3. **`BusinessException extends RuntimeException`**:
   - Fields: `HttpStatus status`, `String errorCode`
   - Example usage: `throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email already registered");`
4. **`CorrelationIdFilter extends OncePerRequestFilter`**:
   - Request header `X-Correlation-Id` තිබේ නම් reuse කරන්න, නැත්නම් `UUID.randomUUID().toString()` generate කරන්න.
   - `MDC.put("correlationId", id)` සහ response header `X-Correlation-Id` දෙකටම දාන්න.
   - `finally` block එකේ `MDC.remove("correlationId")` අනිවාර්යයෙන් කරන්න (thread leak නවත්තන්න!).
   - Logging pattern එකට `[%X{correlationId}]` එකතු කරන්න.
5. **`GlobalExceptionHandler` (`@RestControllerAdvice`)**:
   - `BusinessException` → matching HTTP status + `errorCode`
   - `MethodArgumentNotValidException` → `400 Bad Request` + `fieldErrors` map
   - `AccessDeniedException` → `403 Forbidden`
   - `AuthenticationException` / `BadCredentialsException` → `401 Unauthorized`
   - `HttpMessageNotReadableException` → `400 Bad Request`
   - Generic `Exception` → `500 Internal Server Error` (stack trace **log** කරන්න, client එකට **leak කරන්න එපා**!)

**Day 4 Done නම්:** All errors return consistent `ErrorResponse` JSON with `correlationId` (never raw Spring Whitelabel error page).

---

### Day 5 — User Entity, JWT Service & Spring Security (`auth/` + `config/`)

1. **`Role.java` (Enum):** `OPERATOR`, `OWNER_ADMIN`
2. **`User.java` (`@Entity`, `@Table(name = "users")`):**
   - `Long id` (`BIGSERIAL`, `GenerationType.IDENTITY`)
   - `String email` (`nullable = false, unique = true`)
   - `String passwordHash` (`@Column(name = "password_hash", nullable = false)`)
   - `String fullName` (`@Column(name = "full_name", nullable = false)`)
   - `@Enumerated(EnumType.STRING) Role role`
   - `OffsetDateTime createdAt` (`@Column(name = "created_at", nullable = false, insertable = false, updatable = false)`)
3. **`UserRepository extends JpaRepository<User, Long>`:**
   - `Optional<User> findByEmailIgnoreCase(String email);`
   - `boolean existsByEmailIgnoreCase(String email);`
4. **Password Hashing (`PasswordEncoder` Bean):**
   - `BCryptPasswordEncoder` bean එක define කරන්න.
   - **Real Seed Hash Step:** Demo passwords දෙකට real BCrypt hashes generate කරලා `db/init.sql` එක update කරන්න (volume reset කරන්න: `docker compose down -v` → `docker compose up -d`).
5. **`JwtService.java` (`jjwt` `0.12.6` API):**
   - **වැදගත්:** `0.11.x` deprecated methods (`setSubject`, `parserBuilder`) වෙනුවට `0.12.6` methods (`subject`, `issuedAt`, `expiration`, `signWith(key)`, `Jwts.parser().verifyWith(key).build().parseSignedClaims(token)`) භාවිත කරන්න.
   - Claims: `subject = user.email`, `role = user.role.name()`, `uid = user.id`, `name = user.fullName`.
   - Secret key bytes UTF-8 වලින් අරගෙන `Keys.hmacShaKeyFor(...)` (minimum 32 bytes / 256 bits).
6. **`JwtAuthenticationFilter extends OncePerRequestFilter`:**
   - `Authorization: Bearer <token>` header parse කරලා validate කරන්න.
   - Valid නම් `UsernamePasswordAuthenticationToken(email, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)))` එක `SecurityContextHolder` එකේ set කරන්න.
   - Invalid/expired token නම් context set නොකර `filterChain.doFilter(...)` යවන්න (SecurityConfig entry point එකෙන් clean `401` JSON යවනවා).
7. **`SecurityConfig.java` (`@EnableWebSecurity`, `@EnableMethodSecurity`):**
   - CSRF disabled (stateless REST JWT API).
   - Session policy: `SessionCreationPolicy.STATELESS`.
   - **Public endpoints (`permitAll`):**
     - `POST /api/v1/auth/login`
     - `GET /api/v1/public/trace/**` (Week 2+ සඳහා ready)
     - `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`
   - **Admin-only endpoint:**
     - `POST /api/v1/auth/register` → `.hasRole("OWNER_ADMIN")`
   - **Everything else:** `.authenticated()`.
   - **Custom JSON Handlers (වැදගත්!):**
     - `authenticationEntryPoint` → `401 Unauthorized` + `ErrorResponse` JSON (`correlationId` සමඟ)
     - `accessDeniedHandler` → `403 Forbidden` + `ErrorResponse` JSON (`correlationId` සමඟ)
   - Filter order: `CorrelationIdFilter` → `JwtAuthenticationFilter` → `UsernamePasswordAuthenticationFilter`.

**Day 5 Done නම්:** Spring Boot `ddl-auto: validate` pass වෙනවා `User` entity එකත් එක්ක, Swagger UI open වෙනවා, protected path එකකට token නැතුව ගියොත් JSON `401` එනවා.

---

### Day 6 — Auth Service & Auth Controller (`FR-01`)

**DTOs (with Jakarta `@Valid` annotations):**
- `LoginRequest( @Email @NotBlank String email, @NotBlank String password )`
- `RegisterRequest( @Email @NotBlank String email, @NotBlank @Size(min = 8) String password, @NotBlank String fullName, @NotNull Role role )` *(defaulting or validating `OPERATOR` / `OWNER_ADMIN`)*
- `UserResponse( Long id, String email, String fullName, Role role, OffsetDateTime createdAt )` *(**never** return `passwordHash`!)*
- `AuthResponse( String accessToken, String tokenType, long expiresInMs, UserResponse user )`

**`AuthService` Logic:**
1. **`login(LoginRequest)`:**
   - Email lowercase/trim කරලා DB එකෙන් හොයන්න.
   - නැත්නම් හෝ `passwordEncoder.matches(...)` false නම් → `BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password")` (user enumeration වළක්වන්න generic message!).
   - JWT generate කරලා `AuthResponse` return කරන්න.
2. **`register(RegisterRequest)`:**
   - Duplicate email check → `409 Conflict` (`EMAIL_EXISTS`).
   - `passwordEncoder.encode(...)` කරලා save කරන්න.
   - `UserResponse` return කරන්න (`201 Created`).
3. **`getCurrentUser(String email)`** *(optional `GET /api/v1/auth/me` helper — Week 4 React `AuthContext` එකට super useful!)*

**`AuthController` (Thin Controller — logic නැත, delegate to `AuthService`):**
- `POST /api/v1/auth/login` → `200 OK` + `ApiResponse<AuthResponse>`
- `POST /api/v1/auth/register` (`@PreAuthorize("hasRole('OWNER_ADMIN')")` double defense alongside `SecurityConfig`) → `201 Created` + `ApiResponse<UserResponse>`
- `GET /api/v1/auth/me` (authenticated) → `200 OK` + `ApiResponse<UserResponse>`

**Day 6 Done නම්:** Login, Admin Register, සහ `/auth/me` Swagger UI හෝ Postman එකෙන් end-to-end වැඩ කරනවා.

---

### Day 7 — Smoke Testing, Unit Test & Week 1 Git Commit

**Smoke Test Matrix (8 Checks — Postman / Thunder Client / `curl.exe`):**

| # | Request | Token | Expected HTTP & Result |
| :---: | :--- | :--- | :--- |
| **1** | `POST /api/v1/auth/login` (valid `OWNER_ADMIN`) | None | `200 OK` + `accessToken` + `X-Correlation-Id` header |
| **2** | `POST /api/v1/auth/login` (valid `OPERATOR`) | None | `200 OK` + `accessToken` (`role: OPERATOR`) |
| **3** | `POST /api/v1/auth/login` (wrong password) | None | `401 Unauthorized` + `ErrorResponse` (`INVALID_CREDENTIALS`) |
| **4** | `POST /api/v1/auth/login` (invalid email format) | None | `400 Bad Request` + `fieldErrors.email` |
| **5** | `GET /api/v1/auth/me` | None | `401 Unauthorized` (custom JSON `ErrorResponse`) |
| **6** | `GET /api/v1/auth/me` | Valid `OPERATOR` JWT | `200 OK` + user info (**no `passwordHash`**) |
| **7** | `POST /api/v1/auth/register` (new operator) | Valid `OPERATOR` JWT | `403 Forbidden` (RBAC enforced!) |
| **8** | `POST /api/v1/auth/register` (new operator) | Valid `OWNER_ADMIN` JWT | `201 Created` + new user persisted in PostgreSQL |

**Mini Automated Tests (`AuthServiceTest.java` — JUnit 5 + Mockito):**
- `login` succeeds with valid credentials and returns JWT.
- `login` throws `401` `BusinessException` on wrong password.
- `register` throws `409` `BusinessException` on duplicate email.

**Run tests & commit:**
```powershell
cd services/core-api
mvn test
```
Git commit (`feat: week 1 scaffold, db schema, common handlers, jwt auth and rbac`).

---

## 5. Common Pitfalls & Troubleshooting (2nd-Year Lifesavers)

| ගැටලුව | හේතුව | විසඳුම |
| :--- | :--- | :--- |
| **`init.sql` වෙනස් කළත් DB එක update නොවීම** | Docker volume (`pg_data`) already exists නම් `docker-entrypoint-initdb.d` නැවත run නොවේ. | `docker compose down -v` run කරලා නැවත `docker compose up -d` ගහන්න *(dev data reset වෙනවා)*. |
| **`SchemaManagementException` (ddl-auto: validate)** | `init.sql` column type (`NUMERIC` vs `DOUBLE PRECISION` හෝ `BIGSERIAL` vs `INT`) JPA field එකට match නොවීම. | `BIGSERIAL` ↔ `Long`, `NUMERIC(10,4)` ↔ `BigDecimal`, `TIMESTAMPTZ` ↔ `OffsetDateTime`/`Instant` හරියට match කරන්න. |
| **`WeakKeyException` on JWT startup** | HS256 secret key එක bytes 32කට වඩා කෙටි වීම. | `.env` එකේ `JWT_SECRET` අක්ෂර 32+ (prefer 48–64) දාන්න. |
| **PowerShell එකේ `curl` error එනවා** | Windows PowerShell 5.1 එකේ `curl` කියන්නේ `Invoke-WebRequest` alias එකක්. | `curl.exe` භාවිත කරන්න හෝ Postman / Swagger UI භාවිත කරන්න. |
| **`401` / `403` responses HTML හෝ empty body එනවා** | Custom `AuthenticationEntryPoint` / `AccessDeniedHandler` register නොකිරීම. | `SecurityConfig.exceptionHandling(...)` වලින් `ObjectMapper` හරහා `ErrorResponse` JSON ලියන්න. |
| **Login fail for seeded user** | `init.sql` එකේ තියෙන hash string එක plain/wrong BCrypt hash එකක් වීම. | Spring `BCryptPasswordEncoder().encode("...")` output එක paste කරලා `docker compose down -v` + `up -d` කරන්න. |

---

## 6. Week 1 Completion Checklist

- [x] Repo folders, `.gitignore`, `.env.example` created (`.env` not tracked by Git)
- [x] `docker compose up -d` starts `dehydratwin-postgres` cleanly (`healthy`)
- [x] `db/init.sql` creates all 9 tables with `CHECK` constraints, FKs, indexes & seed data (real BCrypt hashes)
- [x] `services/core-api` boots with `spring.jpa.hibernate.ddl-auto: validate`
- [x] `ApiResponse<T>`, `ErrorResponse`, `BusinessException`, `GlobalExceptionHandler`, `CorrelationIdFilter` working
- [x] `CorsConfig` & `OpenApiConfig` (Swagger Bearer JWT) working
- [x] `JwtService` (`jjwt` 0.12.6), `JwtAuthenticationFilter`, `SecurityConfig` working with JSON `401`/`403`
- [x] `POST /api/v1/auth/login`, `POST /api/v1/auth/register` (`OWNER_ADMIN` only), `GET /api/v1/auth/me` working
- [x] All 8 smoke checks + `AuthServiceTest` & `AuthSecurityMvcTest` pass
- [x] Week 1 changes committed to Git

---

## 7. Week 1 එකෙන් Internship Interview එකේදී කතා කරන්න පුළුවන් කරුණු

1. *"මම `ddl-auto: validate` + versioned `db/init.sql` භාවිත කරලා DB schema constraints (`CHECK`, `FK`) සහ JPA entities අතර drift වෙන එක startup එකේදීම අල්ලගත්තා."*
2. *"මම stateless **JWT + RBAC** හදලා `OPERATOR` role එකට admin-only endpoints (`POST /api/v1/auth/register`) වලින් `403 Forbidden` JSON error එකක් enforce කළා."*
3. *"මම `CorrelationIdFilter` (`MDC`) + `GlobalExceptionHandler` + unified `ApiResponse<T>` / `ErrorResponse` pattern එක දාලා every request/error trace කරන්න පුළුවන් විදිහට හැදුවා."*

---

**ඊළඟ සතිය (Week 2 Preview):** Machine & Food Profiles CRUD, Batch Lifecycle State Machine (`PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD` / `REJECTED`), CCP $a_w$ Auto-`HOLD`, Corrective Actions + `OWNER_ADMIN` approval, immutable `audit_events`, සහ Public QR Traceability endpoint.
