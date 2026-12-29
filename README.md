# DehydraTwin — Smart Machine Dehydration Optimizer & HACCP Traceability Platform

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3.3.5](https://img.shields.io/badge/Spring_Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)
![Python 3.11](https://img.shields.io/badge/Python-3.11-3776AB?logo=python&logoColor=white)
![FastAPI + SciPy](https://img.shields.io/badge/FastAPI-SciPy-009688?logo=fastapi&logoColor=white)
![React 18 + TypeScript](https://img.shields.io/badge/React_18-TypeScript-61DAFB?logo=react&logoColor=black)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

**DehydraTwin** is a polyglot full-stack web platform for **mechanical food dehydration** (electric hot-air tray dryers, convection cabinet dryers, and heat-pump dryers). It combines **SciPy thin-layer drying kinetics curve fitting** and **3-stage temperature/cost scheduling** with **strict HACCP Water Activity ($a_w$) Critical Control Point (CCP) enforcement**, dual-layer immutable audit trails, privacy-safe public QR verification, and printable A4 compliance certificates.

> **Scope Boundary:** Mechanical / machine food dehydration only. Open-sun drying, solar dryers, and external weather APIs are intentionally excluded.

![DehydraTwin Drying Kinetics & Residual Diagnostics](docs/screenshots/03-batch-kinetics-charts.png)

---

## Application Screenshots

| Login & Sandbox Roles | Production Batches Dashboard |
| :---: | :---: |
| ![Login Page](docs/screenshots/01-login.png) | ![Dashboard](docs/screenshots/02-dashboard.png) |

| HACCP `HOLD` & QR Traceability | Immutable Audit Log (`OWNER_ADMIN`) |
| :---: | :---: |
| ![HOLD & Approval Gate](docs/screenshots/04-haccp-hold-approval.png) | ![Immutable Audit Log](docs/screenshots/05-audit-log.png) |

| Public QR Trace Page (Privacy-Safe) | A4 Printable Compliance Certificate |
| :---: | :---: |
| ![Public QR Trace Page](docs/screenshots/06-public-qr-trace.png) | ![Printable Certificate](docs/screenshots/07-print-certificate.png) |

---

## 1. Problems Solved

1. **Moisture Content $\neq$ Water Activity ($a_w$):** Tracking weight reduction alone does not guarantee microbial safety. Bacteria thrive above $a_w > 0.91$ and yeasts/molds grow around $a_w \approx 0.60\text{–}0.88$. DehydraTwin enforces per-commodity $a_w$ thresholds (e.g., FDA reference $a_w \le 0.60$ for dried vegetables/spices) before batch release.
2. **Constant-Temperature Energy Waste & Case Hardening:** Running mechanical dryers at a single fixed temperature causes outer-shell crusting (*case hardening*) or excessive electricity bills (`LKR/kWh`). DehydraTwin fits 4 thin-layer mathematical models and generates a $T_{\text{cap}}$-bounded 3-stage drying schedule with transparent `LKR` electricity cost estimates.
3. **Manual HACCP Paperwork Failures:** Breached CCP checks automatically place batches on `HOLD` atomically, block `OPERATOR` accounts from approving release (`403 Forbidden`), require a compliant `retest_aw` corrective action before `OWNER_ADMIN` sign-off, and record every action into an append-only audit table.

---

## 2. System Architecture & Batch Lifecycle

### Polyglot 3-Service Architecture

```mermaid
flowchart LR
    U["Operator / Owner_Admin Browser"] -->|"HTTPS / JSON + JWT"| WEB["React + TypeScript UI (apps/web)"]
    Q["Customer / Auditor (QR Scan)"] -->|"GET /trace/:qrToken"| WEB
    WEB -->|"REST /api/v1/* (Axios)"| API["Spring Boot 3.3.5 Core API (services/core-api)"]
    API -->|"JPA (ddl-auto: validate)"| DB[("PostgreSQL 16 (9 Tables + JSONB)")]
    API -->|"REST POST /ml/kinetics/fit + X-Correlation-Id"| ML["Python FastAPI + SciPy Engine (services/ml-engine)"]
```

### Enforced HACCP Batch Lifecycle State Machine

```mermaid
stateDiagram-v2
    [*] --> PLANNED : Create Batch
    PLANNED --> DRYING : Start Drying Cycle
    DRYING --> QA_CHECK : Move to QA Check
    QA_CHECK --> PASSED : CCP Check Compliant (measuredAw <= limitAw)
    QA_CHECK --> HOLD : CCP Breach (Atomic Auto-HOLD)
    HOLD --> HOLD : Submit Corrective Action + retestAw
    HOLD --> PASSED : OWNER_ADMIN Approve (requires retestAw <= limitAw)
    HOLD --> REJECTED : OWNER_ADMIN Reject
    PASSED --> [*]
    REJECTED --> [*]
```

---

## 3. Key Engineering Highlights

- **Stateless JWT + Double-Defense RBAC:** Enforced at both URL filter-chain level (`SecurityConfig`) and method level (`@PreAuthorize`) for `OPERATOR` vs. `OWNER_ADMIN`, returning structured `401` / `403` `ErrorResponse` JSON.
- **Atomic HACCP Auto-`HOLD` & Re-test Gate:** `HaccpService` snapshots `target_aw_max` into `batch_ccp_logs.limit_aw`, compares `BigDecimal` values strictly via `compareTo()`, atomically transitions non-compliant batches to `HOLD`, and blocks `HOLD → PASSED` unless a `SUBMITTED` corrective action carries `retest_aw <= limit_aw`.
- **Dual-Layer Append-Only Audit Log (`audit_events`):** Zero `PUT`/`PATCH`/`DELETE` endpoints at the API layer **plus** a PostgreSQL `BEFORE UPDATE OR DELETE` trigger (`trg_audit_events_immutable`) that rejects even direct SQL tampering.
- **End-to-End Request Correlation:** `CorrelationIdFilter` (`MDC`) generates/propagates `X-Correlation-Id` across Spring Boot logs, `ApiResponse<T>` / `ErrorResponse` payloads, `audit_events`, and outbound `RestClient` calls to FastAPI.
- **Fault-Isolated Scientific Microservice:** `MlEngineClient` enforces `5s` connect / `15s` read timeouts and maps FastAPI downtime cleanly to `503 ML_ENGINE_UNAVAILABLE` while core HACCP batch workflows remain operational (`200 OK`).
- **Schema-First Database Validation:** Single `db/init.sql` with `CHECK` constraints, foreign keys, indexes, and `JSONB` columns (`@JdbcTypeCode(SqlTypes.JSON)`) verified at startup via `spring.jpa.hibernate.ddl-auto: validate`.
- **Privacy-Safe QR & Browser Print Certificate:** Unauthenticated `GET /api/v1/public/trace/{qrToken}` uses a strict allowlist DTO (`PublicTraceResponse` — zero emails, password hashes, or internal `LKR` costs), paired with a `@media print` A4 certificate (`window.print()`).

---

## 4. Quick Start (Single-Command Docker Compose)

**Prerequisites:** Docker Desktop (with Docker Compose v2).

```powershell
# 1. Clone repository
git clone https://github.com/Pasindu-Mapa/dehydratwin.git
cd dehydratwin

# 2. Create local .env from template
Copy-Item .env.example .env

# 3. Build and start all 4 containers (PostgreSQL 16 + FastAPI + Spring Boot + Nginx React UI)
docker compose up --build -d

# 4. Check container health
docker compose ps
```

| Service | Local URL | Purpose |
| :--- | :--- | :--- |
| **React Web UI** | http://localhost:5173 | Main application + `/trace/:qrToken` public page |
| **Spring Boot Core API** | http://localhost:8080/swagger-ui/index.html | Interactive OpenAPI / Swagger UI (Bearer JWT) |
| **FastAPI ML Engine** | http://localhost:8000/docs | Scientific kinetics curve-fitting OpenAPI UI |
| **PostgreSQL 16** | `localhost:5432` | Database (`dehydratwin`) initialized via `db/init.sql` |

### Local Sandbox Demo Accounts *(For Local / Sandbox Evaluation Only)*

| Role | Email | Password | Capabilities |
| :--- | :--- | :--- | :--- |
| **`OPERATOR`** | `operator@dehydratwin.local` | `Operator@123` | Create batches, run drying kinetics (presets/CSV), log CCP $a_w$ checks, submit corrective actions, print certificates |
| **`OWNER_ADMIN`** | `admin@dehydratwin.local` | `Admin@123` | Manage users, create/edit Machine & Food profiles, approve/reject `HOLD` batches, inspect immutable `audit_events` |

---

## 5. Manual Local Development & Running Tests

If you prefer running the services directly on your host machine while keeping PostgreSQL in Docker:

```powershell
# 1. Start only PostgreSQL 16
docker compose up -d postgres

# 2. Run & test Python FastAPI ML Engine (Python 3.11+)
cd services/ml-engine
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m pytest -v
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000

# 3. Run & test Spring Boot Core API (Java 21+, Maven 3.9+)
cd ../../services/core-api
mvn test
mvn spring-boot:run

# 4. Run & build React Frontend (Node.js 20+ / 22+)
cd ../../apps/web
npm.cmd install
npm.cmd run build
npm.cmd run dev
```

---

## 6. Scientific Modeling, Datasets & Limitations

### Thin-Layer Drying Kinetics Models (`scipy.optimize.curve_fit`)

| Model | Mathematical Form | Fitted Parameters |
| :--- | :--- | :--- |
| **Newton (Lewis)** | $MR(t) = \exp(-k \cdot t)$ | $k$ |
| **Page** | $MR(t) = \exp(-k \cdot t^n)$ | $k, n$ |
| **Henderson–Pabis** | $MR(t) = a \cdot \exp(-k \cdot t)$ | $a, k$ |
| **Modified Page** | $MR(t) = \exp(-(k \cdot t)^n)$ | $k, n$ |

All converged models report **$R^2$**, **$\text{RMSE}$**, **$\text{MAE}$**, and **residual points** ($MR_{\text{obs}} - MR_{\text{pred}}$). Model selection ranks by lowest $\text{RMSE}$ with a parameter-count tie-breaker to discourage overfitting. Stage temperatures are strictly bounded by $T_{\text{cap}} = \min(T_{\text{machine,max}}, T_{\text{food,safe}})$, and estimated electricity cost uses:

$$\text{Est. Cost (LKR)} = P_{\text{rated}} \ (\text{kW}) \times t_{\text{total}} \ (\text{h}) \times R_{\text{tariff}} \ (\text{LKR/kWh})$$

### Reference Datasets & Provenance Disclosure

| Preset Key | Commodity & Conditions | Reference Mendeley Data DOI |
| :--- | :--- | :--- |
| `ginger` | Ginger Slices (2 mm, 60 °C convective drying) | `10.17632/zkvb73tn79.2` |
| `beetroot` | Beetroot Cubes (10 mm, 65 °C convective drying) | `10.17632/zkvb73tn79.2` |
| `oyster_mushroom` | Oyster Mushroom (*Pleurotus ostreatus*, 60 °C tray dryer) | `10.17632/y8yrky75b2.1` |

> **Scientific Honesty & Model Limitations:**
> - **Dataset Provenance (`SYNTHETIC_CALIBRATED_DEMO`):** The bundled CSV files in [`datasets/`](./datasets/README.md) are calibrated representative thin-layer curves reflecting the experimental regimes reported in the cited Mendeley DOIs for deterministic testing and demos — not verbatim raw laboratory spreadsheets. Raw Mendeley CSVs can be dropped into `datasets/` or uploaded directly in the UI.
> - **Curve Fit $\neq$ Food-Safety Guarantee:** Empirical thin-layer curves depend on slice thickness, tray loading density, and airflow, and predict dimensionless *Moisture Ratio ($MR$)* — **never** *Water Activity ($a_w$)*. Final batch release always requires a direct $a_w$ CCP measurement.
> - **Constant-Power Cost Approximation:** `LKR` electricity estimates assume steady rated power draw and exclude heater duty-cycling, heat-pump COP variations, and ambient humidity fluctuations.

---

## 7. Cloud Deployment & Database Backup Notes

### Cloud Deployment Checklist
1. **PostgreSQL 16 (Neon / Supabase / Render):** Execute [`db/init.sql`](./db/init.sql) once to create the 9 tables, `trg_audit_events_immutable` trigger, and initial profiles.
2. **FastAPI `ml-engine` (Render / Railway Docker):** Deploy `services/ml-engine/Dockerfile` (supports dynamic `$PORT`).
3. **Spring Boot `core-api` (Render / Railway Docker):** Deploy from repo root with `services/core-api/Dockerfile` (bakes `/app/datasets` inside image). Set **new random 64-char `JWT_SECRET`**, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `ML_ENGINE_URL`, and `CORS_ALLOWED_ORIGINS` (exact HTTPS frontend origin, **no trailing slash**).
4. **React `apps/web` (Vercel / Netlify / Render Static):** Root `apps/web`, build `npm run build`, output `dist`, env `VITE_API_BASE_URL=<live-core-api-url>`. SPA rewrites (`/* -> /index.html`) are pre-configured in [`apps/web/vercel.json`](./apps/web/vercel.json) and [`apps/web/public/_redirects`](./apps/web/public/_redirects).
   - *Free-Tier Cold Start Note:* On free cloud tiers that sleep after inactivity, the initial request may take ~30–60 seconds to wake the containers.

### Logical Database Backup & Restore
```powershell
# Backup
docker exec dehydratwin-postgres pg_dump -U dehydra_user -d dehydratwin > backup.sql

# Restore into a fresh database
Get-Content backup.sql | docker exec -i dehydratwin-postgres psql -U dehydra_user -d dehydratwin
```

---

## 8. Repository Structure & Documentation

```text
dehydratwin/
├── apps/web/                           # React 18 + Vite + TypeScript + Tailwind + Recharts + Nginx Dockerfile
├── services/core-api/                  # Java 21 + Spring Boot 3.3.5 + JWT/RBAC + JPA + Multi-stage Dockerfile
├── services/ml-engine/                 # Python 3.11 + FastAPI + SciPy/NumPy/Pandas + Dockerfile
├── db/init.sql                         # 9 PostgreSQL tables + immutability trigger + seed data
├── datasets/                           # Ginger, Beetroot, Oyster Mushroom CSVs + DOI provenance README
├── docs/
│   ├── SRS_and_Business_Report.md      # Full Business Analysis, SRS (FR/NFR), ERD & Risk Matrix
│   └── screenshots/                    # Portfolio UI screenshot guide
├── 2.ReadMe/project plan.md            # Original 5-week 2nd-Year Internship MVP scope & guardrails
├── 3.project development steps/        # Week 1 – Week 5 day-by-day engineering plans & checklists
├── docker-compose.yml                  # Single-command 4-service stack
└── .env.example                        # Safe environment variable template
```

- **Full Business Report & SRS:** [`docs/SRS_and_Business_Report.md`](./docs/SRS_and_Business_Report.md)
- **Dataset Provenance & CSV Spec:** [`datasets/README.md`](./datasets/README.md)
- **Weekly Engineering Plans:** [`Week 1`](./3.project%20development%20steps/week%201.md) · [`Week 2`](./3.project%20development%20steps/week%202.md) · [`Week 3`](./3.project%20development%20steps/week%203.md) · [`Week 4`](./3.project%20development%20steps/week%204.md) · [`Week 5`](./3.project%20development%20steps/week%205.md)
