# Week 5 Implementation Plan
## Full Dockerization, Testing Polish, Live Cloud Deployment, Portfolio `README.md` & Interview Prep (`dehydratwin`)

| කොටස | විස්තරය |
| :--- | :--- |
| **සතිය** | Week 5 of 5 (Release, Deployment & Portfolio Polish) |
| **ප්‍රධාන ඉලක්කය** | Multi-service `Dockerfile`s + Full `docker-compose.yml` + `.dockerignore` + Final QA & DB Backup Drill + Live Cloud Deployment + Root `README.md` (Screenshots, Architecture Diagram, DOIs, Limitations) + Interview Prep |
| **අදාළ SRS Requirements** | `NFR-01` (Prod Secrets & CORS), `NFR-05` (Scientific Honesty), `NFR-07` (Single-Command Docker Reproducibility) · Section 10.3 (Deployment & Backup Plan) |
| **ඇස්තමේන්තුගත කාලය** | දින 7ක් (දිනකට ~පැය 1.5 – 2) |
| **පූර්ව අවශ්‍යතාව** | Weeks 1–4 Complete ([week 1.md](./week%201.md) – [week 4.md](./week%204.md)), `main` pushed to GitHub (`Pasindu-Mapa/dehydratwin`) |
| **ආශ්‍රිත ලේඛන** | [project plan.md](../2.ReadMe/project%20plan.md) · [SRS_and_Business_Report.md](../docs/SRS_and_Business_Report.md) · [datasets/README.md](../datasets/README.md) |

---

## 1. Week 5 අවසානයේ අනිවාර්යයෙන් තිබිය යුතු දේ (Exit Criteria)

සතිය 5 අවසාන වන විට project එක **100% Internship-Ready Portfolio** එකක් විය යුතුයි:
1. **Single-Command Full Stack Docker (`docker compose up --build -d`):** `postgres` (`:5432`), `ml-engine` (`:8000`), `core-api` (`:8080`), සහ `web` (Nginx `:5173` / `:80`) containers 4ම clean boot වී **end-to-end** වැඩ කිරීම (internal Docker DNS + `datasets/` mounted/copied + SPA rewrite rule).
2. **All Automated Tests Green + Backup Drill:** `pytest` (6+), `mvn test` (29+), `npm.cmd run build`, සහ `pg_dump` / `psql` backup-restore check එක pass වීම.
3. **Live Public Deployment (Optional/Recommended):** Deployed HTTPS frontend + backend + ML engine + PostgreSQL (exact CORS origins, strong random `JWT_SECRET`, SPA `/* -> /index.html` fallback).
4. **Root Portfolio `README.md` + Screenshots (`docs/screenshots/`):** Clean GitHub landing page එකේ Live Link, Mermaid architecture diagram, screenshots (Login, Dashboard, Drying Curve + Residuals, Audit Log, Public QR, Print Certificate), exact run commands, Mendeley DOIs + `SYNTHETIC_CALIBRATED_DEMO` disclosure, සහ scientific limitations.
5. **Clean GitHub Repo & Interview Readiness:** Zero committed secrets, clean commit history, tagged release (`v1.0.0-mvp`), සහ CV / interview talking points ready.

> **Week 5 Scope Rule:** Kubernetes, Helm, Terraform, ELK/Sentry, හෝ heavy GitHub Actions CI/CD දාන්න එපා! MVP එක ship කරලා **live link + crisp README + screenshots** තියෙන එක තමයි 2nd-year internship එකට ලොකුම value එක. *(Optional bonus: 15-line lightweight GitHub Actions build-check workflow එකක් කැමති නම් පමණක් later add කරන්න.)*

---

## 2. Week 5 එකේදී අලුතින් එකතු වෙන Files

```text
dehydration-mvp/
├── .dockerignore                               # Exclude .git, .env, node_modules, .venv, target
├── docker-compose.yml                          # Update: all 4 services (postgres, ml-engine, core-api, web)
├── README.md                                   # NEW: Main GitHub portfolio README (currently missing!)
├── docs/
│   ├── SRS_and_Business_Report.md              # Existing baseline report (add live link & v1.0 notes)
│   └── screenshots/                            # Clean UI screenshots for README.md
│       ├── 01-login.png
│       ├── 02-dashboard.png
│       ├── 03-batch-kinetics-charts.png
│       ├── 04-haccp-hold-approval.png
│       ├── 05-audit-log.png
│       ├── 06-public-qr-trace.png
│       └── 07-print-certificate.png
├── services/
│   ├── ml-engine/
│   │   ├── .dockerignore
│   │   └── Dockerfile                          # python:3.11-slim + requirements.txt + uvicorn
│   └── core-api/
│       ├── .dockerignore
│       └── Dockerfile                          # Multi-stage eclipse-temurin:21-jdk -> 21-jre
└── apps/
    └── web/
        ├── .dockerignore
        ├── Dockerfile                          # Multi-stage node:22-alpine -> nginx:alpine
        └── nginx.conf                          # SPA fallback (try_files $uri /index.html)
```

---

## 3. Day-by-Day Implementation Plan (Days 1–7)

### Day 1 — `Dockerfile`s & `.dockerignore` Files (3 Services)

1. **`.dockerignore` (root + per service):**
   - Exclude `.git`, `.env`, `apps/web/.env`, `node_modules`, `dist`, `.venv`, `__pycache__`, `.pytest_cache`, `target`, `*.log`, `docs/screenshots`.
2. **`services/ml-engine/Dockerfile`:**
   - Base: `python:3.11-slim`
   - Copy `requirements.txt` → `pip install --no-cache-dir -r requirements.txt`
   - Copy `app/` → run `uvicorn app.main:app --host 0.0.0.0 --port 8000`
   - Add container `HEALTHCHECK` calling `http://127.0.0.1:8000/health` (via `python -c "import urllib.request..."` so `curl` isn't even needed!).
3. **`services/core-api/Dockerfile` (Multi-stage Maven + Java 21):**
   - Stage 1 (`maven:3.9-eclipse-temurin-21`): Copy `pom.xml`, download deps (`mvn dependency:go-offline`), copy `src/`, build `mvn package -DskipTests`.
   - Stage 2 (`eclipse-temurin:21-jre-alpine`): Copy built `target/core-api-0.1.0-SNAPSHOT.jar` as `app.jar`, copy `datasets/` (or mount via compose volume), expose `8080`, run as **non-root user**, `ENTRYPOINT ["java", "-jar", "/app/app.jar"]`.
   - *Important:* Note `services/core-api/pom.xml` targets Java 21 (`maven.compiler.release=21`), which matches `eclipse-temurin:21` cleanly!
4. **`apps/web/nginx.conf` & `apps/web/Dockerfile`:**
   - Stage 1 (`node:22-alpine`): Accept `ARG VITE_API_BASE_URL=http://localhost:8080` → `ENV VITE_API_BASE_URL=$VITE_API_BASE_URL` → `npm ci` → `npm run build`.
   - Stage 2 (`nginx:1.27-alpine`): Copy `dist/` to `/usr/share/nginx/html` and `nginx.conf` with:
     ```nginx
     location / {
         try_files $uri $uri/ /index.html;
     }
     ```
     *(Critical: ensures direct reload of `/trace/:qrToken` or `/batches/3` returns `200` instead of `404`!)*

**Day 1 Done නම්:** `Dockerfile`s 3ම සහ `.dockerignore` files ready.

---

### Day 2 — Full 4-Service `docker-compose.yml` & Clean Container Test

**Key Internal Docker DNS Fixes (important!):**
- `core-api` container එක ඇතුළේ `localhost` කියන්නේ `core-api` container එකමයි — Postgres/FastAPI නෙවෙයි!
- ඒ නිසා `docker-compose.yml` එකේ `core-api` environment variables set කරන්න:
  - `SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/${POSTGRES_DB:-dehydratwin}`
  - `SPRING_DATASOURCE_USERNAME: ${POSTGRES_USER:-dehydra_user}`
  - `SPRING_DATASOURCE_PASSWORD: ${POSTGRES_PASSWORD}`
  - `ML_ENGINE_URL: http://ml-engine:8000`
  - `DATASETS_DIR: /app/datasets` *(mount `./datasets:/app/datasets:ro` so presets work inside Docker!)*
  - `JWT_SECRET: ${JWT_SECRET}`
  - `CORS_ALLOWED_ORIGINS: http://localhost:5173,http://localhost:8080`
- `depends_on` with `condition: service_healthy` on `postgres` and `ml-engine` so `core-api` boots cleanly after DB & ML are ready!
- **Run & Verify:**
  *(Stop any local host processes on `:8000`, `:8080`, `:5173` first to avoid port conflicts!)*
  ```powershell
  docker compose up --build -d
  docker compose ps
  curl.exe -s "http://localhost:8000/health"
  curl.exe -s -o NUL -w "API OpenAPI HTTP: %{http_code}`n" "http://localhost:8080/v3/api-docs"
  curl.exe -s -o NUL -w "Web SPA /trace reload HTTP: %{http_code}`n" "http://localhost:5173/trace/test"
  ```
- **Verify preset dataset inside container:** Login → create batch → run `?preset=ginger` → confirms `DATASETS_DIR=/app/datasets` + `ML_ENGINE_URL=http://ml-engine:8000` both work inside Docker!

**Day 2 Done නම්:** Single `docker compose up --build -d` launches the entire 4-service platform smoothly from scratch.

---

### Day 3 — Final Testing Polish, Security Check & Backup/Restore Drill

1. **Automated Test Sweep:**
   - `services/ml-engine`: `.\.venv\Scripts\python.exe -m pytest -v` (6/6 pass)
   - `services/core-api`: `mvn test` (29/29 pass)
   - `apps/web`: `npm.cmd run typecheck && npm.cmd run build` (0 errors)
   - *(Optional Polish: `vite.config.ts` එකේ `manualChunks` දාලා Recharts chunk split කරලා `> 500 kB` Vite build warning එක අයින් කරන්න.)*
2. **Database Backup & Restore Drill (SRS Section 10.3):**
   ```powershell
   # Logical backup
   docker exec dehydratwin-postgres pg_dump -U dehydra_user -d dehydratwin > backup_week5.sql

   # Verify non-empty dump (and delete temp dump after checking — DO NOT commit *.sql backups!)
   Get-Item backup_week5.sql | Select-Object Name, Length
   Remove-Item backup_week5.sql
   ```
   *(Optional: add `*.sql` exception check or put test dumps outside repo / in `%TEMP%` so you don't accidentally commit DB dumps!)*
3. **Pre-Deploy Security Checklist:**
   - `git ls-files | Select-String "\.env$"` → must return **empty** (only `.env.example` committed!).
   - Generate a **brand-new 64-char random `JWT_SECRET`** for cloud deployment (never reuse the local dev string!).
   - Double-check `PublicTraceResponse` never leaks emails/hashes/costs.
   - Note in README that demo accounts are **local/sandbox evaluation accounts only**.

**Day 3 Done නම්:** All tests, backup drill, and secret hygiene checks pass 100%.

---

### Day 4 — Live Cloud Deployment (Student-Friendly / Free Tiers)

Choose one simple architecture (all support HTTPS automatically):

| Service | Recommended Hosting Option | Required Environment Variables |
| :--- | :--- | :--- |
| **PostgreSQL 16** | **Neon**, **Supabase**, or **Render Postgres** | Initialize schema & seed data once by running `db/init.sql` via `psql` or SQL Editor |
| **FastAPI (`ml-engine`)** | **Render Web Service** (Docker, Root: `services/ml-engine`) or **Railway** | `PORT=8000` (check platform `$PORT` binding in Dockerfile `CMD` if needed!) |
| **Spring Boot (`core-api`)** | **Render Web Service** (Docker, Root: repo root with `-f services/core-api/Dockerfile` so `datasets/` is included!) or **Railway** | `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` (new random!), `ML_ENGINE_URL` (live FastAPI URL), `CORS_ALLOWED_ORIGINS` (exact live frontend URL, **no trailing slash!**), `DATASETS_DIR=/app/datasets` |
| **React (`apps/web`)** | **Vercel** or **Netlify** or **Render Static Site** (Root: `apps/web`, Build: `npm run build`, Output: `dist`) | `VITE_API_BASE_URL` = live Spring Boot HTTPS URL · **Add SPA Rewrite:** `/* → /index.html (200)` (`vercel.json` / `_redirects`) |

> **Free-Tier Cold Start Tip:** Render free services spin down after inactivity (~30–60s first wake-up). Mention `"First request may take ~30–60s due to free-tier cold start"` right next to your live link in `README.md` — recruiters appreciate honesty and won't think the app is broken!
> *(Also note: free-tier `ml-engine` + `core-api` might need `readTimeout` bumped slightly in `RestClientConfig` if FastAPI cold-starts — or simply wake `/health` before demos!)*

**Post-Deploy Smoke Check:**
- Open live HTTPS frontend → Login → Create batch → Run `ginger` preset → Trigger CCP auto-`HOLD` → CA → Admin Approve → Scan QR on your **actual phone** → Print Certificate preview!

**Day 4 Done නම්:** Live HTTPS URL working end-to-end (including direct mobile QR scan!).

---

### Day 5 — Visual QA & Screenshots (`docs/screenshots/`)

Open the live app (or `http://localhost:5173`) and capture **7 crisp desktop screenshots** (`1440×900`, plus 1 mobile screenshot for QR trace!):
1. `01-login.png` — Login page
2. `02-dashboard.png` — Dashboard with KPI cards & batches table
3. `03-batch-kinetics-charts.png` — **Hero Shot!** Recharts Drying Curve + Residual Plot + Best Model metrics + 3-Stage Schedule
4. `04-haccp-hold-approval.png` — Batch in `HOLD` with Corrective Action & `OWNER_ADMIN` approval gate
5. `05-audit-log.png` — Immutable Audit Log showing `correlationId` trail
6. `06-public-qr-trace.png` — Mobile-sized Public QR Traceability card (`/trace/:qrToken`)
7. `07-print-certificate.png` — Browser Print / Save PDF preview of A4 Compliance Certificate

*(Before taking screenshots, ensure you don't show real personal emails or secrets — only the demo `@dehydratwin.local` accounts!)*

**Day 5 Done නම්:** `docs/screenshots/` contains crisp, portfolio-ready images.

---

### Day 6 — Root Portfolio `README.md` & Docs Polish

Write a clean, scannable root `README.md` (recruiters spend **~30–60 seconds** reading a repo README — make the top half shine!):
1. **Title, Tagline & Stack Badges** (`React`, `TypeScript`, `Java 21`, `Spring Boot 3.3.5`, `Python 3.11`, `FastAPI`, `SciPy`, `PostgreSQL 16`, `Docker`).
2. **Live Demo Link** (+ cold-start note + sandbox demo account credentials clearly labeled *Public Demo Sandbox*).
3. **Hero Screenshot** (`docs/screenshots/03-batch-kinetics-charts.png`) + compact screenshot gallery table.
4. **Why This Project?** (3 concise bullets: Moisture vs. $a_w$, constant-temp energy waste/case hardening, manual HACCP errors).
5. **Architecture Diagram (Mermaid):** `React` → `Spring Boot` → `PostgreSQL 16` + `FastAPI/SciPy`.
6. **Key Engineering Highlights:** RBAC (`403`), atomic CCP auto-`HOLD` (`@Transactional`), DB trigger append-only `audit_events`, `JSONB`, `X-Correlation-Id`, `503` resilience, privacy-safe QR DTO.
7. **Quick Start (`docker compose up --build -d`)** + manual dev commands (`uvicorn`, `mvn`, `npm.cmd`).
8. **Scientific Datasets, Citations & Limitations (Honesty Section!):**
   - Exact Mendeley DOIs (`10.17632/zkvb73tn79.2`, `10.17632/y8yrky75b2.1`)
   - Explicit **`SYNTHETIC_CALIBRATED_DEMO`** provenance note
   - Fit metrics snapshot (`R²`, `RMSE`, `MAE`) & explicit disclaimer: *MR curve-fit ≠ Water Activity ($a_w$) food-safety certification; constant-power LKR estimate excludes heat-pump COP variations.*
9. **Links to Docs:** [SRS_and_Business_Report.md](../docs/SRS_and_Business_Report.md), [datasets/README.md](../datasets/README.md), and Weekly Development Plans (`week 1.md` – `week 5.md`).

**Day 6 Done නම්:** `README.md` renders crisply on GitHub with images and valid Mermaid diagram.

---

### Day 7 — Release Tag (`v1.0.0-mvp`), GitHub Push & Internship Interview Prep

1. **Final Clean Commit, Tag & Push:**
   ```powershell
   git add -A
   git status --short
   git commit -m "feat: complete week 5 dockerization, portfolio README and v1.0.0-mvp release"
   git tag -a v1.0.0-mvp -m "DehydraTwin 2nd-Year Internship MVP v1.0.0"
   git push origin main --tags
   ```
2. **GitHub Repo Polish:**
   - Add Repo **Description** & **Website** (live URL) + **Topics** (`spring-boot`, `react`, `fastapi`, `scipy`, `postgresql`, `docker`, `haccp`, `full-stack`).
3. **Final CV Bullet Points (2–3 concise bullets):**
   - *"Built **DehydraTwin**, a polyglot full-stack dehydration optimizer & HACCP traceability platform using **React/TypeScript, Java 21 Spring Boot, Python FastAPI/SciPy, PostgreSQL 16, and Docker Compose**."*
   - *"Enforced stateless **JWT + RBAC** (`401`/`403`), atomic CCP water-activity auto-`HOLD` workflows, dual-layer append-only audit logs (API + PostgreSQL trigger), `X-Correlation-Id` tracing, and privacy-safe public QR verification."*
   - *"Integrated **SciPy nonlinear curve fitting** (*Newton, Page, Henderson–Pabis, Modified Page*) with `R²`/`RMSE`/`MAE` residual diagnostics, $T_{\text{cap}}$-bounded 3-stage drying schedules, LKR cost estimation, and graceful `503` service degradation."*
4. **Practice Answering These 5 Likely Interview Questions:**
   1. *Why use both Java (Spring Boot) and Python (FastAPI) instead of just one backend?* → Separation of concerns (transactional RBAC/HACCP in Spring Boot vs. mature SciPy numerical optimization in Python) + `503` fault isolation.
   2. *How do you prevent an `OPERATOR` from bypassing a `HOLD` batch?* → State machine guard (`409`) blocking manual `PASSED` jumps + `SecurityConfig` & `@PreAuthorize` (`403`) + `retest_aw` check inside `@Transactional` approval.
   3. *What makes `audit_events` truly immutable?* → No `PUT`/`PATCH`/`DELETE` endpoints at API layer **plus** a PostgreSQL `BEFORE UPDATE OR DELETE` trigger blocking even direct SQL edits.
   4. *Why show residuals and a disclaimer instead of just "99.9% accuracy"?* → Scientific honesty: residuals reveal systematic bias; small datasets risk overfitting; Moisture Ratio ≠ Water Activity ($a_w$).
   5. *What happens if the Python ML container crashes?* → Explicit `RestClient` timeouts (`5s`/`15s`) + `ResourceAccessException` mapped to clean `503 ML_ENGINE_UNAVAILABLE`, while core HACCP batch/CCP workflows remain `200 OK`.

---

## 4. Common Pitfalls & Troubleshooting

| ගැටලුව | හේතුව | විසඳුම |
| :--- | :--- | :--- |
| **`core-api` fails to connect to Postgres in Docker** | Using `localhost:5432` instead of Docker service name. | `docker-compose.yml` එකේ `SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/...` set කරන්න. |
| **`ml-engine` returns `404` / `Connection refused` from `core-api` in Docker** | Using `localhost:8000` instead of `ml-engine:8000`. | `ML_ENGINE_URL=http://ml-engine:8000` set කරන්න. |
| **Presets return `DATASETS_DIR_NOT_FOUND` in Docker** | `datasets/` folder not mounted/copied into `core-api` container. | `./datasets:/app/datasets:ro` mount කරලා `DATASETS_DIR=/app/datasets` set කරන්න. |
| **Frontend still calls `localhost:8080` after deploy** | `VITE_API_BASE_URL` missing during `npm run build` (build-time var!). | Cloud build env එකේ හෝ Dockerfile `ARG` එකේ `VITE_API_BASE_URL` set කරලා **rebuild** කරන්න. |
| **CORS error on live site** | Trailing slash in `CORS_ALLOWED_ORIGINS` (`https://app.vercel.app/` vs `https://app.vercel.app`). | Exact origin without trailing slash set කරන්න! |
| **Direct reload on `/trace/<token>` returns `404`** | Missing SPA fallback rewrite. | Nginx `try_files $uri $uri/ /index.html;` හෝ `vercel.json` / `_redirects` add කරන්න. |
| **Render/cloud app ignores port `8000`/`8080`** | Cloud injects dynamic `$PORT` env var. | Start command එකේ `--port ${PORT:-8000}` / `-Dserver.port=${PORT:-8080}` support කරන්න. |

---

## 5. Week 5 Completion Checklist

- [x] `.dockerignore` + Dockerfiles created for `ml-engine`, `core-api` (multi-stage JDK→JRE), and `web` (multi-stage Node→Nginx with SPA rewrite)
- [x] Full 4-service `docker-compose.yml` boots cleanly (`postgres`, `ml-engine`, `core-api`, `web` all `healthy`) and passes end-to-end preset/CSV/HACCP check
- [x] All automated tests green (`pytest` 6/6, `mvn test` 29/29, `npm.cmd run build` zero warnings/errors) + `pg_dump` backup drill verified
- [x] Secret hygiene confirmed (no `.env`, no `*.sql` dumps, no weak prod `JWT_SECRET`)
- [ ] Live cloud deployment verified over HTTPS *(ready to deploy on Neon/Render/Vercel using your cloud accounts — configs `vercel.json`, `_redirects`, dynamic `$PORT`, and `/app/datasets` already baked in)*
- [x] `docs/screenshots/` populated with 6–7 clean screenshots *(all 7 screenshots captured, reviewed & embedded in root `README.md`)*
- [x] Root portfolio `README.md` completed (Mermaid diagrams, quick start, Mendeley DOIs, `SYNTHETIC_CALIBRATED_DEMO` disclosure, limitations, cloud deploy & backup guides, docs links)
- [x] Committed, tagged (`v1.0.0-mvp`), and pushed to GitHub (`origin/main --tags`)

---

## 6. Post-MVP Stretch Goals (Optional — Only After `v1.0.0-mvp` Is Live!)

- **Stretch A (~1 Week):** Mini Module #3 — `POST /ml/isotherm/fit` (`mGAB`) + `POST /ml/shelf-life/simulate` (`LDPE` vs `Metallized BOPP` vs `Al-Foil` `WVTR`).
- **Stretch B (~1–2 Weeks):** Mini Module #2 — Simulated Virtual Dryer Live Monitor (chamber temp vs. setpoint, RH%, `LKR/kWh` counter, `Heater Drop` / `Stuck Damper` toggles).
- **Final Year Project (3rd/4th Year):** Computer vision quality grading (Gemini Vision / OpenCV + curated local dataset), ESP32/MQTT live sensor telemetry, and Flyway migrations.
