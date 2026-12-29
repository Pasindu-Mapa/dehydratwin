# Business Report & Software Requirements Specification (SRS)
## Smart Machine Dehydration Optimizer & HACCP Traceability Platform (`dehydratwin`)

| Metadata | Details |
| :--- | :--- |
| **Document ID** | `DOC-DEHYDRA-SRS-001` |
| **Version** | `1.0` (MVP Baseline) |
| **Edition** | 2nd-Year Software Engineering Internship Edition |
| **Status** | Draft — Baseline for Implementation |
| **Date** | 2026-12-29 |
| **Project Scope** | Mechanical / Machine Food Dehydration Only |
| **Primary Stack** | React (Vite) · Spring Boot 3.3.5 (Java 21) · FastAPI (Python 3.11 + SciPy) · PostgreSQL 16 |
| **Source Plan** | [project plan.md](../2.ReadMe/project%20plan.md) |

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [Business Problem, Context & Objectives](#2-business-problem-context--objectives)
3. [Scope, Assumptions & Constraints](#3-scope-assumptions--constraints)
4. [Stakeholders, User Roles & Permission Matrix](#4-stakeholders-user-roles--permission-matrix)
5. [Functional Requirements (SRS — FR)](#5-functional-requirements-srs--fr)
6. [Non-Functional Requirements (SRS — NFR)](#6-non-functional-requirements-srs--nfr)
7. [Feasibility Analysis & Cost/Benefit Framework](#7-feasibility-analysis--costbenefit-framework)
8. [System Architecture & Technical Design Summary](#8-system-architecture--technical-design-summary)
9. [Scientific Modeling & HACCP Compliance](#9-scientific-modeling--haccp-compliance)
10. [Testing Strategy, Risk Matrix & Deployment Plan](#10-testing-strategy-risk-matrix--deployment-plan)
11. [Roadmap, Sprint Plan & Future Enhancements](#11-roadmap-sprint-plan--future-enhancements)
12. [Appendix A — Glossary](#appendix-a--glossary)
13. [Appendix B — Planned Repository & Documentation Layout](#appendix-b--planned-repository--documentation-layout)

---

## 1. Executive Summary

The **Smart Machine Dehydration Optimizer & HACCP Traceability Platform (`dehydratwin`)** is a lightweight, full-stack web platform engineered for small-to-medium mechanical food dehydration operations using electric hot-air tray dryers, convection cabinet dryers, or heat-pump dryers.

Commercial food drying frequently suffers from three interconnected operational failures:
1. **Misjudging food safety by relying solely on weight loss (Moisture Content)** rather than **Water Activity ($a_w$)**.
2. **Inefficient constant-temperature machine operation**, leading to wasted electricity (over-drying), surface crusting (**case hardening**), or unsafe residual moisture (under-drying).
3. **Error-prone manual HACCP paperwork**, which weakens accountability when Critical Control Points (CCPs) are breached.

To address these gaps within a realistic **5-week solo internship MVP timeline**, `dehydratwin` combines two core capabilities in a clean **3-service polyglot architecture** (`React` + `Spring Boot` + `Python FastAPI`) backed by `PostgreSQL 16`:
- **HACCP Batch & Traceability Core (Simplified Module #5):** Role-based batch lifecycle management (`PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD` / `REJECTED`), automatic `HOLD` on CCP $a_w$ breach, mandatory corrective-action sign-off by `OWNER_ADMIN`, append-only audit logs, public QR traceability pages, and browser-printable compliance certificates.
- **Drying Kinetics & Stage Schedule Optimizer (Focused Module #1):** Scientific thin-layer curve fitting (`Newton`, `Page`, `Henderson–Pabis`, optional `Modified Page`) using `SciPy` over public Mendeley datasets or user-uploaded CSV files, reporting transparent goodness-of-fit metrics (`R²`, `RMSE`, `MAE`, residuals), generating a **3-stage machine drying schedule**, and estimating electricity cost in `LKR`.

This report serves as both the **Business Analysis Report** and the **Software Requirements Specification (SRS)** guiding implementation, testing, deployment, and internship evaluation.

---

## 2. Business Problem, Context & Objectives

### 2.1 Current Industry Pain Points

| Pain Point | Operational Cause | Business & Safety Impact |
| :--- | :--- | :--- |
| **Moisture Content vs. Water Activity Confusion** | Operators track weight reduction alone without enforcing $a_w$ thresholds. | Microorganisms depend on *available* water, not total moisture. Bacteria thrive above $a_w > 0.91$; yeasts and molds grow around $a_w \approx 0.60\text{–}0.88$. Unsafe batches risk spoilage, recalls, and foodborne illness. |
| **Energy Waste & Over-Drying** | Dryers run at a single fixed temperature without a modeled drying curve. | Excess operating hours increase electricity bills (`LKR/kWh`) without improving safety or shelf stability. |
| **Case Hardening & Quality Loss** | Excessive initial temperature dries the outer shell too fast. | Moisture remains trapped inside the product core, degrading texture and creating hidden microbial risk. |
| **Manual HACCP Record Errors** | Paper logs lack enforced approval gates and tamper-evident history. | Operators can accidentally release non-compliant batches; audits require slow manual reconstruction. |
| **Weak Batch Traceability** | No customer- or auditor-facing digital record per production batch. | Buyers cannot quickly verify drying compliance, food type, or QA release status. |

### 2.2 Business Objectives & Measurable Targets

| ID | Objective | Measurable Success Indicator (MVP Target) |
| :--- | :--- | :--- |
| **OBJ-01** | Prevent premature release of unsafe batches | **100%** of CCP breaches ($a_w$ exceeding `food_profiles.target_aw_max`) automatically transition the batch to `HOLD` and block `OPERATOR` from marking it `PASSED` (`403 Forbidden`). |
| **OBJ-02** | Establish tamper-evident HACCP accountability | **100%** of state transitions, CCP checks, corrective actions, and approvals write an append-only row in `audit_events` linked by `correlation_id`. |
| **OBJ-03** | Replace guesswork drying with curve-fitted guidance | Fit at least 3 thin-layer models (`Newton`, `Page`, `Henderson–Pabis`) via `SciPy` on public Mendeley datasets and CSV uploads, displaying `R²`, `RMSE`, `MAE`, residuals, and a 3-stage schedule. |
| **OBJ-04** | Surface energy cost awareness for operators/owners | Display an estimated batch electricity cost in `LKR` derived from `rated_power_kw × total_hours × electricity_rate_lkr_per_kwh`. |
| **OBJ-05** | Deliver instant batch verification & reporting | Every batch exposes a unique public QR traceability URL (`/trace/:qrToken`) and a browser-printable compliance certificate (`window.print()`). |
| **OBJ-06** | Ship a clean, maintainable portfolio MVP | All Core MVP features deployed and documented within **5 weeks**, runnable locally via a single `docker-compose.yml`. |

> **Scientific Honesty Note:** Objectives focus on *engineering correctness, process enforcement, and transparent modeling* rather than claiming unverified commercial energy-savings percentages or lab-grade food-safety certification.

---

## 3. Scope, Assumptions & Constraints

### 3.1 Scope Boundary

**Strict Domain Boundary:** This platform addresses **mechanical / machine food dehydration only** (electric hot-air tray dryers, convection cabinet dryers, heat-pump dryers). Open-sun drying, solar dryers, and external weather APIs are excluded.

| Classification | Items Included |
| :--- | :--- |
| **In-Scope — Core MVP (Weeks 1–5)** | • JWT Authentication & 2-role RBAC (`OPERATOR`, `OWNER_ADMIN`)<br>• Machine Profiles & Food Profiles CRUD<br>• Batch Lifecycle State Machine (`PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD` / `REJECTED`)<br>• CCP $a_w$ logging with automatic `HOLD` on breach<br>• Corrective Actions & re-test $a_w$ submission (`OPERATOR`) + approval (`OWNER_ADMIN` only)<br>• Immutable append-only `audit_events` log with `correlation_id`<br>• Drying Kinetics Curve Fitting (`Newton`, `Page`, `Henderson–Pabis`, optional `Modified Page`) via FastAPI + SciPy<br>• Preset Mendeley datasets + custom CSV upload<br>• 3-Stage Machine Drying Schedule + estimated `LKR` electricity cost<br>• Public QR Traceability page (`/trace/:qrToken`) + Printable compliance report (`window.print()`) |
| **Stretch Goals (Post-MVP Only)** | • **Stretch A — Mini Module #3:** `POST /ml/isotherm/fit` (`mGAB` model only) + `POST /ml/shelf-life/simulate` comparing packaging `WVTR` (LDPE vs. Metallized BOPP vs. Al-Foil)<br>• **Stretch B — Mini Module #2:** Simple virtual dryer simulator view (chamber temp vs. setpoint, RH%, `LKR/kWh` counter, `Heater Drop` / `Stuck Damper` fault toggles) |
| **Explicitly Out-of-Scope (Deferred / FYP)** | • Solar drying, open-sun drying, live weather APIs<br>• Gemini Vision / OpenCV quality grading & local image dataset curation (reserved for Final Year Project)<br>• XGBoost / heavy ML model benchmarking<br>• Mobile (Android/iOS) or Desktop native apps<br>• RabbitMQ, Kafka, MongoDB, Kubernetes, Flyway multi-version migrations, server-side PDF engines (e.g., OpenPDF), and complex CI/CD pipelines |

### 3.2 Assumptions

1. **Dataset Compatibility:** Reference Mendeley datasets (*Ginger* / *Beetroot* — `DOI: 10.17632/zkvb73tn79.2`; *Oyster Mushroom* — `DOI: 10.17632/y8yrky75b2.1`) and uploaded CSV files represent controlled drying time-series containing at minimum time (`time_min`) and either `moisture_ratio` or `weight_g` (plus optional `temperature_c`).
2. **Manual Sensor Entry in MVP:** Physical IoT hardware integration is not part of the MVP; operators manually input measured $a_w$ and temperature readings during CCP checks.
3. **Reference Regulatory Thresholds:** Default target limits follow general FDA food-safety guidance ($a_w < 0.60$ for dried vegetables; $a_w < 0.60\text{–}0.85$ for dried fruits), configurable per food profile by `OWNER_ADMIN`.
4. **Electricity Pricing Model:** Cost estimation assumes constant rated power draw (`rated_power_kw × total_hours × electricity_rate_lkr_per_kwh`) as a simplified planning estimate, not utility-grade sub-metering.
5. **Browser Environment:** Users access the web application via modern desktop or mobile browsers with print-to-PDF support.

### 3.3 Constraints

- **Timeline:** 5 weeks total development time (Weeks 1–5).
- **Team Size:** Solo developer (2nd-year Software Engineering student).
- **Architectural Simplicity:** Single PostgreSQL database initialized via `db/init.sql` (`ddl-auto: validate`), unified `docker-compose.yml`, and ~25–30 core source files across `apps/web`, `services/core-api`, and `services/ml-engine`.
- **Budget:** Zero paid third-party APIs required for the Core MVP (no commercial vision APIs, SMS gateways, or managed message brokers).

---

## 4. Stakeholders, User Roles & Permission Matrix

### 4.1 Stakeholder Summary

| Stakeholder / Role | Description | Primary Goals |
| :--- | :--- | :--- |
| **`OPERATOR`** (System Role) | Production floor staff operating mechanical dryers. | Start batches, run drying kinetics schedules, log drying data and CCP $a_w$ readings, and submit corrective actions when batches enter `HOLD`. |
| **`OWNER_ADMIN`** (System Role) | Facility owner, QA manager, or system administrator. | Manage users, configure machine/food safety profiles, review corrective actions, approve/reject `HOLD` batches, and inspect immutable audit logs. |
| **Customer / Auditor** (Public, Unauthenticated) | End buyers, retail partners, or food-safety auditors. | Scan a batch QR code to verify food type, compliance status (`PASSED` / `HOLD` / `REJECTED`), and basic traceability metadata without creating an account. |
| **Evaluator / Recruiter** (Portfolio Stakeholder) | Internship interviewer or university assessor. | Inspect clean architecture, RBAC enforcement, polyglot Java–Python integration, scientific rigor, and live deployed functionality. |

### 4.2 Role-Based Access Control (RBAC) Matrix

| Capability / Action | `OPERATOR` | `OWNER_ADMIN` | Public (Unauthenticated) |
| :--- | :---: | :---: | :---: |
| Login (`POST /api/v1/auth/login`) | ✅ | ✅ | — |
| Register new `OPERATOR` user | ❌ (`403`) | ✅ | ❌ (`401`) |
| View Machine & Food Profiles (`GET`) | ✅ | ✅ | ❌ (`401`) |
| Create / Update Machine & Food Profiles (`POST`/`PUT`) | ❌ (`403`) | ✅ | ❌ (`401`) |
| Create Batch & View Batches | ✅ | ✅ | ❌ (`401`) |
| Run Drying Kinetics Fit (CSV or preset) | ✅ | ✅ | ❌ (`401`) |
| Record CCP $a_w$ Check (triggers Auto-`HOLD`) | ✅ | ✅ | ❌ (`401`) |
| Submit Corrective Action & Re-test $a_w$ | ✅ | ✅ | ❌ (`401`) |
| Approve / Reject `HOLD` Batch (`HOLD` → `PASSED`/`REJECTED`) | ❌ (`403`) | ✅ | ❌ (`401`) |
| View Immutable `audit_events` Log | ❌ (`403`) | ✅ | ❌ (`401`) |
| Print Batch Compliance Report (`window.print()`) | ✅ | ✅ | ❌ (`401`) |
| View Public QR Traceability Page (`/trace/:qrToken`) | ✅ | ✅ | ✅ |

---

## 5. Functional Requirements (SRS — FR)

### 5.1 Functional Requirements Catalog

Priorities follow the MoSCoW scale: **Must** (Core MVP), **Should** (MVP Polish / Stretch), **Could** (Post-MVP Stretch).

| ID | Module | Requirement Description | Actor | Priority | Acceptance Criteria |
| :--- | :--- | :--- | :--- | :---: | :--- |
| **FR-01** | Auth & RBAC | Users shall authenticate via email/password and receive a signed JWT containing user identity and role (`OPERATOR` or `OWNER_ADMIN`). Only `OWNER_ADMIN` shall register new users. | Both / Admin | **Must** | Invalid credentials return `401`. Unauthenticated access to protected endpoints returns `401`. `OPERATOR` calling `/auth/register` returns `403`. |
| **FR-02** | Machine Profiles | `OWNER_ADMIN` shall create and update machine profiles (`name`, `dryer_type`, `tray_count`, `max_temp_c`, `rated_power_kw`, `electricity_rate_lkr_per_kwh`). Both roles may view profiles. | Admin (W), Both (R) | **Must** | Validation rejects negative `rated_power_kw`, zero `tray_count`, or invalid `max_temp_c` (`400`). `OPERATOR` write returns `403`. |
| **FR-03** | Food Profiles | `OWNER_ADMIN` shall create and update food profiles (`name`, `category`, `target_aw_max`, `max_safe_temp_c`). Both roles may view profiles. | Admin (W), Both (R) | **Must** | `target_aw_max` must lie within `(0, 1)`. Updating a food profile logs an audit event. `OPERATOR` write returns `403`. |
| **FR-04** | Batch Management | Authorized users shall create a food batch linked to a `food_profile` and `machine_profile`, generating a unique `batch_code` and non-guessable `qr_token`. | Both | **Must** | New batches start strictly in `PLANNED` status with non-null unique `qr_token` and positive `batch_weight_kg`. |
| **FR-05** | Batch Lifecycle State Machine | The system shall enforce valid state transitions: `PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD` / `REJECTED`, plus `HOLD` → `PASSED` / `REJECTED` via admin approval only. | Both / Admin | **Must** | Illegal jumps (e.g., `PLANNED` → `PASSED`, or `PASSED` → `DRYING`) throw `BusinessException` and return `400`/`409`. |
| **FR-06** | Drying Kinetics Data Input | Users shall select a pre-loaded Mendeley dataset (*Ginger*, *Beetroot*, *Oyster Mushroom*) or upload a CSV file (`time_min`, `weight_g` or `moisture_ratio`, optional `temperature_c`). | Both | **Must** | Malformed CSVs, missing columns, non-numeric values, or fewer than the minimum required data points return structured `400`/`422` errors. Observations are saved in `drying_observations`. |
| **FR-07** | Thin-Layer Curve Fitting | `core-api` shall call `ml-engine` (`POST /ml/kinetics/fit`) to fit `Newton`, `Page`, and `Henderson–Pabis` (plus optional `Modified Page`) using `scipy.optimize.curve_fit`, returning parameters, `R²`, `RMSE`, `MAE`, residuals, and the best-fit model. | System (`core-api` → `ml-engine`) | **Must** | Best model is selected objectively using fit metrics (`R²`/`RMSE`). Results persist in `kinetics_model_runs` as structured fields + `params_jsonb`. Frontend plots observed vs. fitted curve and residuals using Recharts. |
| **FR-08** | 3-Stage Schedule & Cost Estimate | Based on the best-fit kinetics curve, `machine.max_temp_c`, and `food.max_safe_temp_c`, `ml-engine` shall generate a **3-Stage Drying Schedule** (Stage 1: Gentle Warm-up, Stage 2: Main Drying, Stage 3: Energy-Saving Finish) and estimate electricity cost in `LKR`. | System (`ml-engine`) | **Must** | No stage temperature exceeds `min(machine.max_temp_c, food.max_safe_temp_c)`. Estimated cost equals `rated_power_kw × total_hours × electricity_rate_lkr_per_kwh` and is persisted in `kinetics_model_runs`. |
| **FR-09** | CCP Check & Auto-`HOLD` | Users shall log measured water activity (`measured_aw`) and temperature (`measured_temp_c`) against the active food profile's `target_aw_max` limit. | Both | **Must** | If `measured_aw <= limit_aw`, `is_compliant = true` (eligible for `PASSED`). If `measured_aw > limit_aw`, `is_compliant = false` and batch **automatically transitions to `HOLD`** inside the same database transaction. |
| **FR-10** | Corrective Action & Admin Approval | When a batch is in `HOLD`, `OPERATOR` shall submit a corrective action (`action_taken`) and re-test $a_w$ (`retest_aw`). Only `OWNER_ADMIN` shall approve (`HOLD` → `PASSED`) or reject (`HOLD` → `REJECTED`). | Operator (Submit), Admin (Approve) | **Must** | `OPERATOR` calling `/approve` receives `403 Forbidden`. Approval records `approved_by` and logs an `audit_events` entry. Approval without a corrective action is blocked. |
| **FR-11** | Immutable Audit Trail | The system shall record append-only `audit_events` (`correlation_id`, `actor_email`, `actor_role`, `event_type`, `batch_id`, `summary`, `created_at`) for critical actions. Only `OWNER_ADMIN` may query logs. | System (W), Admin (R) | **Must** | No `PUT`, `PATCH`, or `DELETE` endpoints exist for `audit_events`. `OPERATOR` calling `GET /api/v1/audit-events` receives `403`. |
| **FR-12** | QR Traceability & Print Report | The system shall expose a public read-only page `/trace/:qrToken` backed by `GET /api/v1/public/trace/{qrToken}`, and a printable batch compliance certificate view using `window.print()`. | Public / Both | **Must** | Public endpoint exposes only safe traceability fields (food name, batch code, compliance status, timestamps, safe CCP summary) — **no** user emails, password hashes, or internal costs. Invalid tokens return `404`. |
| **FR-13** | Sorption Isotherm & Shelf-Life *(Stretch A)* | Optional FastAPI endpoints `POST /ml/isotherm/fit` (`mGAB`) and `POST /ml/shelf-life/simulate` comparing `LDPE`, `Metallized BOPP`, and `Al-Foil` packaging `WVTR`. | Both | **Could** | Implemented only after Core MVP is deployed live. |
| **FR-14** | Virtual Dryer Monitor *(Stretch B)* | Optional simulated live view displaying chamber temperature vs. setpoint, RH%, `LKR/kWh` counter, and `Heater Drop` / `Stuck Damper` buttons. | Both | **Could** | Implemented only after Core MVP is deployed live. |

### 5.2 Batch Lifecycle State Machine

```mermaid
stateDiagram-v2
    [*] --> PLANNED : Create Batch
    PLANNED --> DRYING : Start Drying / Run Kinetics
    DRYING --> QA_CHECK : Complete Drying Cycle
    QA_CHECK --> PASSED : CCP Check Compliant (aw <= limit)
    QA_CHECK --> HOLD : CCP Breach (Auto-HOLD)
    HOLD --> HOLD : Submit Corrective Action + Re-test aw
    HOLD --> PASSED : OWNER_ADMIN Approve
    HOLD --> REJECTED : OWNER_ADMIN Reject
    PASSED --> [*]
    REJECTED --> [*]
```

### 5.3 Representative User Stories

- **US-01 (`OPERATOR`):** *As an Operator, I want to upload a drying CSV or choose a Mendeley dataset so that I can see the best-fit drying curve and a safe 3-stage machine temperature schedule.*
- **US-02 (`OPERATOR`):** *As an Operator, I want the system to automatically hold a batch if my entered $a_w$ reading exceeds the safe threshold so that I do not accidentally release unsafe food.*
- **US-03 (`OWNER_ADMIN`):** *As an Owner/Admin, I want to be the only role allowed to approve or reject a `HOLD` batch after reviewing the corrective action and re-test $a_w$, so that HACCP accountability is preserved.*
- **US-04 (`OWNER_ADMIN`):** *As an Owner/Admin, I want to inspect an append-only audit log filtered by batch or event type so that I can verify who performed every critical action.*
- **US-05 (Customer / Auditor):** *As a Customer, I want to scan the QR code on a dried food package and view a public compliance summary without logging in.*

---

## 6. Non-Functional Requirements (SRS — NFR)

| ID | Category | Requirement | Target / Verification Criteria |
| :--- | :--- | :--- | :--- |
| **NFR-01** | **Security & Authorization** | Passwords must be securely hashed (e.g., BCrypt). Protected APIs require valid JWTs. CORS must allow only configured frontend origins. | Unauthenticated → `401`; unauthorized role → `403`; plaintext passwords never stored or returned; secrets loaded via `.env`. |
| **NFR-02** | **Data Integrity & Immutability** | Database schema validated strictly on startup (`spring.jpa.hibernate.ddl-auto: validate`) against `db/init.sql`. `audit_events` must be append-only. | Backend fails fast if schema drifts; no update/delete API endpoints exist for `audit_events`; CCP check + auto-`HOLD` execute atomically (`@Transactional`). |
| **NFR-03** | **Performance** | Responsive web API performance for typical small-batch datasets. | Target `< 500 ms` for standard CRUD endpoints and `< 3–5 s` for FastAPI curve fitting on sample datasets (~10–200 observation rows) under local/MVP single-user-to-small-team load. |
| **NFR-04** | **Reliability & Error Handling** | Uniform API contract (`ApiResponse<T>` / `ErrorResponse`) with `GlobalExceptionHandler` and `CorrelationIdFilter`. Graceful handling of `ml-engine` downtime or SciPy non-convergence. | Every response includes a correlation ID header/field; unhandled stack traces are never leaked to clients; FastAPI timeout returns structured error response. |
| **NFR-05** | **Scientific Transparency** | Never present modeled outputs as certified laboratory measurements. | UI and reports explicitly display `R²`, `RMSE`, `MAE`, residuals, dataset citation DOIs, and a disclaimer stating schedule/cost outputs are estimates. |
| **NFR-06** | **Maintainability & Clean Architecture** | Clear separation of concerns across React UI, Spring Boot thin controllers + `@Service` layer, and modular FastAPI scripts (`kinetics_models.py`, `schedule.py`). | Feature-grouped packages under `com.dehydratwin.*`; documented OpenAPI/Swagger UI exposed by both backends. |
| **NFR-07** | **Portability & Reproducibility** | Entire stack must run identically on any developer machine via Docker. | Single `docker-compose.yml` + `.env.example` boots `postgres`, `ml-engine`, `core-api`, and `web` with seeded demo data from `db/init.sql`. |
| **NFR-08** | **Usability & Accessibility** | Clean, low-clutter UI with a visual Batch Stepper, clear status badges (`PASSED`, `HOLD`, `REJECTED`), responsive layouts, and print-friendly CSS. | `window.print()` produces a readable compliance certificate hiding navigation chrome (sidebar/topbar). |

---

## 7. Feasibility Analysis & Cost/Benefit Framework

### 7.1 Feasibility Matrix

| Dimension | Assessment | Rationale |
| :--- | :---: | :--- |
| **Technical Feasibility** | **High** | Uses mature, well-documented open-source technologies (`React`, `Spring Boot 3.3.5`, `FastAPI`, `SciPy`, `PostgreSQL 16`). Thin-layer drying nonlinear regression via `scipy.optimize.curve_fit` is computationally light and well understood. |
| **Operational Feasibility** | **High** | Two simple roles (`OPERATOR`, `OWNER_ADMIN`), browser-based UI requiring zero client installation, and QR printing compatible with standard office printers. |
| **Schedule Feasibility** | **High** | Deliberate pruning of over-engineered components (no Kafka, MongoDB, K8s, mobile apps, or Vision AI) brings scope cleanly within a **5-week solo timeline**. |
| **Economic / Budget Feasibility** | **High** | 100% open-source software stack and free public Mendeley scientific datasets; zero mandatory paid APIs for the Core MVP. |

### 7.2 Operational Cost/Benefit Framework (Illustrative — No Fabricated Claims)

Because real-world savings depend on specific dryer wattage, commodity thickness, ambient humidity, and local utility tariffs, the platform does **not** hardcode claimed ROI percentages. Instead, it provides a transparent decision metric:

$$\text{Estimated Batch Electricity Cost (LKR)} = P_{\text{rated}} \ (\text{kW}) \times t_{\text{total}} \ (\text{h}) \times R_{\text{tariff}} \ (\text{LKR/kWh})$$

This enables owners to compare schedules consistently (e.g., evaluating shorter optimized finishes vs. prolonged fixed-temperature runs) alongside reduced risk of manual HACCP release errors and faster audit preparation.

---

## 8. System Architecture & Technical Design Summary

### 8.1 High-Level Architecture Diagram

```mermaid
flowchart LR
    U["Operator / Owner_Admin Browser"] -->|"HTTPS / JSON + JWT"| WEB["React Web App (apps/web)"]
    Q["Customer / Auditor (QR Scan)"] -->|"GET /trace/:qrToken"| WEB
    WEB -->|"REST /api/v1/* (Axios)"| API["Spring Boot Core API (services/core-api)"]
    API -->|"JPA (ddl-auto: validate)"| DB[("PostgreSQL 16 (db/init.sql)")]
    API -->|"REST POST /ml/kinetics/fit"| ML["Python FastAPI ML Engine (services/ml-engine)"]
    ML -->|"SciPy curve_fit + Pandas"| ML
```

**Core Architectural Patterns:**
- **Polyglot Separation of Concerns:** Transactional business rules, security, and audit integrity live in `Java 21 / Spring Boot`; numerical curve fitting lives in `Python 3.11 / FastAPI + SciPy`.
- **Standardized Backend Layering:** Thin REST Controllers delegating business logic to `@Service` classes.
- **Unified API Contract:** `ApiResponse<T>` for success payloads and `ErrorResponse` for errors, produced centrally via `GlobalExceptionHandler` and domain-specific `BusinessException`.
- **Request Correlation:** `CorrelationIdFilter` attaches a unique correlation ID to every request and propagates it into `audit_events` for traceability.

### 8.2 Database Design & Entity-Relationship Diagram (PostgreSQL 16 — 9 Tables)

All tables are initialized via a single `db/init.sql` file with seed data (2 demo users, 2 machine profiles, 3 food profiles).

```mermaid
erDiagram
    users ||--o{ food_batches : creates
    users ||--o{ batch_ccp_logs : records
    users ||--o{ corrective_actions : submits_or_approves
    machine_profiles ||--o{ food_batches : processes
    food_profiles ||--o{ food_batches : classifies
    food_batches ||--o{ drying_observations : contains
    food_batches ||--o{ kinetics_model_runs : generates
    food_batches ||--o{ batch_ccp_logs : undergoes
    food_batches ||--o{ corrective_actions : resolves
    food_batches ||--o{ audit_events : references
    batch_ccp_logs ||--o{ corrective_actions : triggers

    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar role "OPERATOR | OWNER_ADMIN"
        timestamp created_at
    }
    machine_profiles {
        bigint id PK
        varchar name
        varchar dryer_type
        int tray_count
        numeric max_temp_c
        numeric rated_power_kw
        numeric electricity_rate_lkr_per_kwh
    }
    food_profiles {
        bigint id PK
        varchar name
        varchar category
        numeric target_aw_max
        numeric max_safe_temp_c
    }
    food_batches {
        bigint id PK
        varchar batch_code UK
        bigint food_profile_id FK
        bigint machine_id FK
        varchar status "PLANNED..REJECTED"
        numeric batch_weight_kg
        varchar qr_token UK
        bigint created_by FK
        timestamp created_at
    }
    drying_observations {
        bigint id PK
        bigint batch_id FK
        numeric time_min
        numeric moisture_ratio
        numeric weight_g
        numeric temp_c
    }
    kinetics_model_runs {
        bigint id PK
        bigint batch_id FK
        varchar best_model
        jsonb params_jsonb
        numeric r2
        numeric rmse
        numeric mae
        jsonb schedule_jsonb
        numeric est_cost_lkr
        timestamp created_at
    }
    batch_ccp_logs {
        bigint id PK
        bigint batch_id FK
        numeric measured_aw
        numeric measured_temp_c
        numeric limit_aw
        boolean is_compliant
        bigint recorded_by FK
        timestamp created_at
    }
    corrective_actions {
        bigint id PK
        bigint batch_id FK
        bigint ccp_log_id FK
        text action_taken
        numeric retest_aw
        bigint submitted_by FK
        bigint approved_by FK
        varchar status
        timestamp created_at
    }
    audit_events {
        bigint id PK
        varchar correlation_id
        varchar actor_email
        varchar actor_role
        varchar event_type
        bigint batch_id FK
        text summary
        timestamp created_at
    }
```

### 8.3 REST API Endpoint Catalog

**Frontend → Spring Boot (`services/core-api`):**

| Method | Path | Access | Purpose |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Public | Authenticate user and issue JWT |
| `POST` | `/api/v1/auth/register` | `OWNER_ADMIN` | Create new `OPERATOR` (or admin) account |
| `GET` | `/api/v1/machines` | Authenticated | List machine profiles |
| `POST` / `PUT` | `/api/v1/machines` | `OWNER_ADMIN` | Create or update machine profile |
| `GET` | `/api/v1/foods` | Authenticated | List food profiles |
| `POST` / `PUT` | `/api/v1/foods` | `OWNER_ADMIN` | Create or update food profile |
| `GET` / `POST` | `/api/v1/batches` | Authenticated | List batches or create new `PLANNED` batch |
| `GET` | `/api/v1/batches/{id}` | Authenticated | Retrieve batch detail, runs, CCP logs, CAs |
| `POST` | `/api/v1/batches/{id}/kinetics/fit` | Authenticated | Upload CSV or select preset → call `ml-engine` |
| `POST` | `/api/v1/batches/{id}/ccp-check` | Authenticated | Record CCP $a_w$ check (auto-`HOLD` on breach) |
| `POST` | `/api/v1/batches/{id}/corrective-actions` | `OPERATOR` / Auth | Submit corrective action & re-test $a_w$ |
| `POST` | `/api/v1/batches/{id}/approve` | `OWNER_ADMIN` | Approve (`PASSED`) or reject (`REJECTED`) a `HOLD` batch |
| `GET` | `/api/v1/audit-events` | `OWNER_ADMIN` | Query immutable append-only audit events |
| `GET` | `/api/v1/public/trace/{qrToken}` | Public | Safe public batch traceability summary |

**Spring Boot → Python FastAPI (`services/ml-engine`):**

| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/health` | Service health check |
| `POST` | `/ml/kinetics/fit` | Thin-layer curve fitting (`R²`, `RMSE`, `MAE`, residuals) + 3-stage drying schedule |

*(Full interactive schemas will be auto-generated by OpenAPI / Swagger in both Spring Boot and FastAPI.)*

### 8.4 UI/UX Pages & Key User Flows

| Page / Route | Component | Primary Capabilities |
| :--- | :--- | :--- |
| `/login` | `LoginPage.tsx` | Email/password login form, JWT session initialization |
| `/` (Dashboard) | `DashboardPage.tsx` | Batch list, status badges, summary KPIs, quick "New Batch" action |
| `/profiles` | `ProfilesPage.tsx` | Machine & Food profiles table (read-only for `OPERATOR`, edit forms for `OWNER_ADMIN`) |
| `/batches/:id` | `BatchDetailPage.tsx` | Unified Hub with Batch Stepper: CSV/preset upload, Recharts drying curve & residual plots (`KineticsChart.tsx`), 3-stage schedule & LKR estimate, CCP check form, Corrective Action & Admin Approval controls, Print/QR Certificate |
| `/audit` | `AuditLogPage.tsx` | `OWNER_ADMIN`-only immutable audit event viewer |
| `/trace/:qrToken` | `PublicTracePage.tsx` | Mobile-friendly public QR scan page showing safe compliance summary |

---

## 9. Scientific Modeling & HACCP Compliance

### 9.1 Source Scientific Datasets

| Commodity | Source | DOI | Usage |
| :--- | :--- | :--- | :--- |
| **Ginger / Beetroot** | Mendeley Data | `10.17632/zkvb73tn79.2` | Pre-loaded sample CSVs & validation benchmarks |
| **Oyster Mushroom** | Mendeley Data | `10.17632/y8yrky75b2.1` | Pre-loaded sample CSV & validation benchmark |
| **Custom Upload** | User CSV | N/A | Required fields: `time_min`, `weight_g` or `moisture_ratio`, optional `temp_c` |

### 9.2 Thin-Layer Drying Kinetics Models

Dimensionless Moisture Ratio ($MR$) is modeled as a function of drying time $t$ (minutes) using `scipy.optimize.curve_fit`:

1. **Newton (Lewis) Model:**
   $$MR(t) = \exp(-k \cdot t)$$
2. **Page Model:**
   $$MR(t) = \exp(-k \cdot t^n)$$
3. **Henderson–Pabis Model:**
   $$MR(t) = a \cdot \exp(-k \cdot t)$$
4. **Modified Page Model *(Optional)*:**
   $$MR(t) = \exp\big(-(k \cdot t)^n\big)$$

### 9.3 Goodness-of-Fit Metrics & Residual Inspection

Each converged model is evaluated using:
- **Coefficient of Determination ($R^2$)** — higher is better (closer to 1.0).
- **Root Mean Square Error ($\text{RMSE}$)** — lower is better (penalizes large deviations).
- **Mean Absolute Error ($\text{MAE}$)** — lower is better (average prediction error).
- **Residual Plot ($MR_{\text{obs}} - MR_{\text{pred}}$ vs. $t$)** — visually highlights systematic bias or underfitting.

### 9.4 3-Stage Machine Drying Schedule

Using the selected best-fit curve and safety ceiling $T_{\text{cap}} = \min(\text{machine.max\_temp\_c}, \ \text{food.max\_safe\_temp\_c})$, the scheduler proposes:
1. **Stage 1 — Gentle Warm-up:** Lower temperature ramp to prevent immediate surface crusting (case hardening).
2. **Stage 2 — Main Drying:** Primary moisture removal stage bounded strictly by $T_{\text{cap}}$.
3. **Stage 3 — Energy-Saving Finish:** Reduced temperature conditioning phase to balance residual moisture and curb electricity waste.

### 9.5 HACCP Critical Control Point (CCP) Logic

- **Critical Limit:** Defined per commodity in `food_profiles.target_aw_max` (reference FDA ranges: vegetables $a_w < 0.60$, fruits $a_w < 0.60\text{–}0.85$).
- **Monitoring:** Operator records `measured_aw` and `measured_temp_c` into `batch_ccp_logs`.
- **Automatic Deviation Control:** Any reading where `measured_aw > limit_aw` immediately sets `food_batches.status = 'HOLD'` and logs a `CCP_BREACH_HOLD` event.
- **Corrective Action & Verification:** Operator logs `action_taken` and `retest_aw`. Final disposition (`PASSED` or `REJECTED`) is restricted exclusively to `OWNER_ADMIN`.
- **Recordkeeping:** Append-only `audit_events` preserve complete chronological traceability.

### 9.6 Scientific Honesty & Model Limitations

- Thin-layer empirical models describe *observed* drying curves under specific sample geometry, load density, airflow, and temperature conditions; extrapolating to untested slice thicknesses or tray loadings introduces error.
- **Moisture Ratio $\neq$ Water Activity ($a_w$):** A fitted drying curve guides scheduling, but **final batch release always requires a direct $a_w$ CCP check**.
- Electricity cost estimates assume constant rated power and omit heat-pump COP variations, cycling duty factors, and ambient losses.
- Small CSV datasets increase parameter sensitivity and risk overfitting on multi-parameter models (e.g., Page vs. Newton).

---

## 10. Testing Strategy, Risk Matrix & Deployment Plan

### 10.1 Test Plan & Key Verification Cases

| Test ID | Layer | Tool | Scenario | Expected Result |
| :--- | :--- | :--- | :--- | :--- |
| **TC-01** | Backend Unit | JUnit 5 / Mockito | Batch transition `PLANNED` → `PASSED` | Throws `BusinessException` (`400`/`409`) |
| **TC-02** | Backend Unit / Integration | JUnit / Spring Security | CCP check with `measured_aw = 0.72` vs. `limit_aw = 0.60` | Batch automatically transitions to `HOLD`; `audit_events` row inserted |
| **TC-03** | Security / RBAC | Spring MockMvc | `OPERATOR` calls `POST /api/v1/batches/{id}/approve` | Returns `403 Forbidden`; status remains `HOLD` |
| **TC-04** | Security / Privacy | Spring MockMvc | Unauthenticated `GET /api/v1/public/trace/{qrToken}` | Returns `200` with safe subset only (no email/hash/cost) |
| **TC-05** | Scientific Unit | PyTest | `POST /ml/kinetics/fit` on valid Ginger CSV | Fits 3 models, returns finite `R²`, `RMSE`, `MAE`, residuals & 3-stage schedule respecting $T_{\text{cap}}$ |
| **TC-06** | Scientific Edge Case | PyTest | Malformed CSV (missing columns / non-numeric / too few rows) | Returns clear `400`/`422` validation error without crashing service |
| **TC-07** | End-to-End UAT | Manual Browser Test | Full journey: Login → Batch → Fit → Breach → CA → Admin Approve → QR Scan → Print | All UI badges, charts, audit log entries, public QR view, and print layout behave as specified |

### 10.2 Risk Register & Mitigation Matrix

| Risk ID | Risk Description | Likelihood | Impact | Mitigation Strategy |
| :--- | :--- | :---: | :---: | :--- |
| **R-01** | SciPy `curve_fit` fails to converge on noisy or short CSVs | Medium | Medium | Provide bounded parameters / sensible initial guesses, enforce minimum row counts, catch runtime convergence errors, and return `422` with clear feedback. |
| **R-02** | `ml-engine` service is temporarily unreachable | Low | Medium | Configure explicit REST timeouts in Spring Boot `RestClientConfig`, handle failures in `GlobalExceptionHandler`, and keep core HACCP features usable independently. |
| **R-03** | Scope creep delaying the 5-week internship deadline | High | High | Freeze Core MVP to Modules #1 (focused) + #5 (simplified); defer Stretch A/B until after live deployment and Vision AI to FYP. |
| **R-04** | Schema drift between JPA entities and SQL script | Low | High | Enforce `ddl-auto: validate` against `db/init.sql` during startup so mismatches fail immediately in dev. |
| **R-05** | Users misinterpret schedule predictions as certified food-safety guarantees | Medium | High | Display explicit disclaimers alongside `R²`/`RMSE`/`MAE` and require direct $a_w$ CCP verification before `PASSED`. |

### 10.3 Deployment, Backup & Recovery Plan

- **Local Development / Demo:** Single `docker-compose.yml` orchestrating 4 containers: `postgres` (PostgreSQL 16 + `db/init.sql`), `ml-engine` (FastAPI), `core-api` (Spring Boot), and `web` (React/Vite). Secrets managed via `.env` (template committed as `.env.example`, never committing real secrets).
- **Database Backup:** Standard logical dump via `pg_dump -U <user> -d <db> > backup.sql` and restore via `psql -U <user> -d <db> < backup.sql`.
- **Clean Dev Reset:** Re-initializing the PostgreSQL volume re-runs `db/init.sql` to restore clean seed data (2 users, 2 machines, 3 foods).
- **Live Deployment (Week 5):** Deploy frontend, Spring Boot API, FastAPI engine, and managed PostgreSQL using free/student-friendly cloud tiers with HTTPS and configured CORS origins.

---

## 11. Roadmap, Sprint Plan & Future Enhancements

### 11.1 5-Week Core MVP Delivery Plan

| Week | Focus Area | Exit Deliverable |
| :--- | :--- | :--- |
| **Week 1** | Setup + Database + Auth | Repo scaffold, `docker-compose.yml`, `db/init.sql` with seed data, Spring Boot JWT + RBAC, `ApiResponse<T>` / `GlobalExceptionHandler` / `CorrelationIdFilter` |
| **Week 2** | Profiles + Batch + HACCP Core | Machine & Food CRUD, Batch lifecycle state machine, CCP auto-`HOLD`, Corrective Actions + `OWNER_ADMIN` approval, append-only `audit_events` |
| **Week 3** | Python FastAPI Kinetics Service | Prepared Mendeley CSV datasets, `scipy.optimize.curve_fit` (`Newton`, `Page`, `Henderson–Pabis`), `R²`/`RMSE`/`MAE` + residuals, 3-stage schedule & LKR estimate, Spring Boot ↔ FastAPI REST bridge |
| **Week 4** | React UI + Charts + QR Print | Login, Dashboard, Profiles, Unified Batch Detail Hub (CSV upload, Recharts curves & residuals, CCP/CA forms, print certificate), Audit Log page, Public `/trace/:qrToken` |
| **Week 5** | Testing + Deploy + Polish | Core unit/integration tests (`TC-01` to `TC-07`), live cloud deployment, clean `README.md` with architecture diagram, screenshots, dataset DOIs, and scientific limitations |

### 11.2 Post-MVP Stretch Goals & Long-Term FYP Direction

1. **Stretch A (~1 Week) — Mini Module #3:** `mGAB` sorption isotherm fitting and packaging `WVTR` shelf-life comparison (`LDPE`, `Metallized BOPP`, `Al-Foil`).
2. **Stretch B (~1–2 Weeks) — Mini Module #2:** Simulated Virtual Dryer Monitor (chamber temp vs. setpoint, RH%, `LKR/kWh` counter, `Heater Drop` / `Stuck Damper` toggles).
3. **Final Year Project (Long-Term):** Computer vision quality grading (Gemini Vision / OpenCV + curated local dataset), real IoT sensor ingestion (MQTT/ESP32 temperature/humidity/weight telemetry), and multi-version Flyway migrations.

---

## Appendix A — Glossary

| Term | Definition |
| :--- | :--- |
| **Water Activity ($a_w$)** | Measure of unbound ("available") water in food on a `0.00–1.00` scale, controlling microbial growth risk. Distinct from total moisture content. |
| **Moisture Ratio ($MR$)** | Normalized dimensionless moisture remaining in a sample over drying time, fitted by thin-layer kinetic models. |
| **HACCP** | *Hazard Analysis and Critical Control Points* — systematic preventive framework for food safety. |
| **CCP** | *Critical Control Point* — a step where control is applied to prevent or reduce a food-safety hazard to an acceptable level (here, final $a_w$ check). |
| **Case Hardening** | Surface crusting caused by overly rapid initial drying, trapping moisture inside the food core. |
| **RBAC** | *Role-Based Access Control* — restricting system capabilities by assigned role (`OPERATOR` vs. `OWNER_ADMIN`). |
| **WVTR** | *Water Vapor Transmission Rate* — rate at which moisture permeates a packaging film (used in Stretch Goal A). |
| **Correlation ID** | Unique per-request identifier propagated across logs and `audit_events` to trace actions end-to-end. |

---

## Appendix B — Planned Repository & Documentation Layout

```text
dehydration-mvp/
├── docs/
│   └── SRS_and_Business_Report.md      # This combined Business Report & SRS baseline
├── apps/web/                           # React (Vite + Tailwind + Recharts + Axios)
├── services/core-api/                  # Java 21 + Spring Boot 3.3.5 + Swagger/OpenAPI
├── services/ml-engine/                 # Python 3.11 + FastAPI + SciPy + Swagger/OpenAPI
├── db/init.sql                         # 9 PostgreSQL tables + seed data
├── datasets/                           # Ginger, Beetroot, Oyster Mushroom CSVs
├── docker-compose.yml                  # Local multi-service stack
├── .env.example                        # Environment variable template
└── README.md                           # Public overview, screenshots, live link & citations
```
