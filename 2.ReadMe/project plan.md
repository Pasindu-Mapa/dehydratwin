# Project Plan (2nd-Year Internship Edition)
## Smart Machine Dehydration Optimizer & HACCP Traceability Platform

> **මෙම සැලැස්මේ ප්‍රධාන අරමුණ:**
> කලින් තිබූ විශාල (3-Phase, 5-Module) industrial platform සැලැස්ම, **2nd Year Software Engineering ශිෂ්‍යයෙකුට තනියම, stress නැතුව, සති 4–5ක් ඇතුළත සම්පූර්ණයෙන් ගොඩනඟා Live Deploy කළ හැකි** සහ **Internship Interview එකකදී 100%ක් විශ්වාසයෙන් පැහැදිලි කළ හැකි** ප්‍රමාණයට සරල කර සැකසීමයි.

---

## 1. ව්‍යාපෘතියේ නීති සහ විෂය පථය (Scope & Guardrails)

**Scope Boundary (විෂය පථයේ සීමාව):**
- **යන්ත්‍ර මගින් ආහාර විජලනය (Machine / Mechanical Dehydration)** සඳහා පමණි (Electric hot-air tray dryer, convection cabinet dryer, heat-pump dryer).
- **Solar drying / Open-sun drying හෝ Live Weather APIs ඇතුළත් නොකරන්න.**

**සරල බව සහ Quality නීති:**
- **Over-engineering නැත:** RabbitMQ, Kafka, MongoDB, Kubernetes, heavy CI/CD, හෝ desktop/mobile apps එපා.
- **සේවා 3ක සරල ව්‍යුහය:** `React` (Frontend) + `Spring Boot` (Backend) + `Python FastAPI` (Scientific API) + `PostgreSQL`.
- **පිරිසිදු Architectural රටා (Interview වලදී අහන දේවල්):** Thin Controllers + `@Service` layer, unified `ApiResponse<T>` / `ErrorResponse`, `GlobalExceptionHandler`, `BusinessException`, `CorrelationIdFilter` (පොඩි class එකක්), සහ `ddl-auto: validate` + තනි `db/init.sql` එකක්.
- **විද්‍යාත්මක අවංකභාවය:** දත්ත මගින් සනාථ කළ නොහැකි lab-grade නිරවද්‍යතා මවා නොපෙන්වන්න; `R²`, `RMSE`, `MAE`, සහ model assumptions/සීමාවන් පැහැදිලිව පෙන්වන්න.
- **භාෂාව:** පැහැදිලි කිරීම් සිංහලෙන්; code, filenames, DB columns, API paths ඉංග්‍රීසියෙන්.

---

## 2. කලින් Plan එකෙන් අපි කපා හැරියේ / කල් දැම්මේ මොනවාද?

2nd-year internship එකක් ලබාගන්න **හැම feature එකක්ම හදන්න ඕන නැහැ.** වැදගත් වෙන්නේ **වෙනස් අදහසක් + පිරිසිදු full-stack code + වැඩ කරන live link එකක්.**

| කොටස | තීරණය | හේතුව |
| :--- | :--- | :--- |
| **Core HACCP + RBAC + Batch Lifecycle + QR** | ✅ **MVP (අනිවාර්යයි)** | Real-world business logic, JWT, RBAC, DB relations interview එකේදී පෙන්වන්න හොඳම කොටස |
| **Module #1: Drying Kinetics (FastAPI + SciPy)** | ✅ **MVP (Standout Feature!)** | අනිත් students ලගේ CRUD/E-commerce projects වලින් ඔබව වෙනස් කරන ප්‍රධාන විද්‍යාත්මක feature එක |
| **Browser Print / PDF Report** | ✅ **MVP (සරල විසඳුම)** | බර server-side OpenPDF library වෙනුවට React print view + `window.print()` ඇති |
| **Module #3: Sorption Isotherm & Shelf-Life** | 🟡 **Stretch Goal A (කාලය තිබ්බොත්)** | Core MVP එක live deploy කළ පසු FastAPI endpoint 2ක් විතරයි එකතු වෙන්නේ |
| **Module #2: Virtual Dryer Live Monitor (WS)** | 🟡 **Stretch Goal B (Bonus)** | සරල simulated chart + `LKR/kWh` cost meter එකක් පමණක් (සංකීර්ණ scale-up physics නැතුව) |
| **XGBoost Regression Comparison** | ❌ **Skip (දැනට එපා)** | කුඩා drying datasets වලට `SciPy` thin-layer models හොඳටම ඇති |
| **Module #4: Gemini Vision + OpenCV + Local Dataset** | ❌ **Out of Scope (FYP එකට තියන්න)** | Time-consuming, API costs/calibration අවශ්‍යයි — 3rd/4th year Final Year Project එකට නියමයි! |
| **V1/V2/V3 Flyway Migrations, Prod Compose, Complex CI** | ❌ **Skip (දැනට එපා)** | තනි `db/init.sql` සහ `docker-compose.yml` එකක් 2nd-year project එකකට ප්‍රමාණවත් |

---

## 3. Core MVP එකෙන් විසඳන ප්‍රධාන ගැටළු (කෙටියෙන්)

1. **Moisture Content ≠ Water Activity ($a_w$):** බර අඩු වීම පමණක් ආරක්ෂාව තහවුරු නොකරයි. බැක්ටීරියා ($a_w > 0.91$) සහ යීස්ට්/පුස් ($a_w > 0.60$–$0.88$) වැළැක්වීමට FDA මාර්ගෝපදේශ අනුව එළවළු $a_w < 0.60$ සහ පලතුරු $a_w < 0.60$–$0.85$ සීමාවේ තබා ගත යුතුය.
2. **අධික විදුලි පරිභෝජනය සහ Case Hardening:** මැෂිම එකම උෂ්ණත්වයකින් දිගටම දැමීම නිසා විදුලි නාස්තිය (over-drying), පිටත කවචය දැඩි වීම (case hardening), හෝ තෙතමනය ඉතිරි වීම (under-drying) සිදුවේ.
3. **අතින් ලියන HACCP වාර්තා දෝෂ:** CCP සීමා කඩ වූ විට ක්‍රමානුකූලව `HOLD` කිරීම, corrective action සටහන් කිරීම, සහ audit log තැබීම.

---

## 4. පරිශීලක භූමිකාවන් (2 Simple Roles)

- **`OPERATOR`:** Batch ආරම්භ කිරීම, CSV upload / drying model run කිරීම, machine readings / CCP $a_w$ check ඇතුළත් කිරීම, සහ `HOLD` වූ batch එකකට corrective action සටහන් කිරීම. *(CCP limits වෙනස් කිරීමට හෝ `HOLD` batch එකක් `PASSED` කිරීමට **අවසර නැත** — `403 Forbidden`.)*
- **`OWNER_ADMIN`:** User accounts කළමනාකරණය, Machine profiles (`kW`, `tray_count`, `LKR/kWh`) & Food profiles (`target_aw_max`, `max_temp_c`) සැකසීම, `HOLD` batches අනුමත කිරීම/ප්‍රතික්ෂේප කිරීම, සහ immutable `audit_events` බැලීම.

---

## 5. Tech Stack (Simplified & Practical)

- **Frontend (`apps/web`):** React (Vite + TypeScript හෝ JavaScript) + Tailwind CSS + Recharts + Axios + `qrcode.react` (හෝ simple QR API/SVG).
- **Backend (`services/core-api`):** Java 21 + Spring Boot 3.3.5 + Spring Security (JWT + RBAC) + Spring Data JPA (`ddl-auto: validate`) + Swagger/OpenAPI + PostgreSQL driver.
- **Scientific Service (`services/ml-engine`):** Python 3.11 + FastAPI + `scipy` + `numpy` + `pandas` (පමණයි — Heavy ML libraries නැත!).
- **Database:** PostgreSQL 16 (තනි database එකක් + `db/init.sql`).
- **Local Dev:** `docker-compose.yml` + `.env.example`.

---

## 6. Core MVP විශේෂාංග (Build These First — Weeks 1–5)

### A) Simplified Module #5: HACCP Batch & Traceability Core
- Machine Profiles & Food Profiles CRUD (`OWNER_ADMIN` write, `OPERATOR` read).
- Batch Lifecycle State Machine:
  `PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD` / `REJECTED`
- CCP Check (උදා: `a_w < 0.60`):
  - සීමාව ඇතුළත නම් → `PASSED` කළ හැක.
  - සීමාව ඉක්මවුවහොත් → ස්වයංක්‍රීයව **`HOLD`** වී `corrective_actions` අනිවාර්ය වේ.
  - `OPERATOR` විසින් corrective action සහ re-test $a_w$ දැමූ පසු, **`OWNER_ADMIN` පමණක්** `HOLD` → `PASSED` හෝ `REJECTED` කළ හැක.
- Immutable / append-only `audit_events` log (insert-only, no update/delete endpoints).
- Public QR Traceability Page (`/trace/:qrToken`) + Printable Batch Compliance Report (`window.print()`).

### B) Focused Module #1: Drying Kinetics & Stage Schedule Optimizer
- Pre-loaded public dataset එකක් තෝරාගැනීම (*Ginger* / *Beetroot* — Mendeley `DOI: 10.17632/zkvb73tn79.2`, *Oyster Mushroom* — `DOI: 10.17632/y8yrky75b2.1`) **හෝ** සරල CSV file එකක් upload කිරීම (`time_min`, `weight_g` / `moisture_ratio`, `temperature_c`).
- `core-api` මගින් FastAPI `POST /ml/kinetics/fit` වෙත යැවීම.
- Python (`scipy.optimize.curve_fit`) මගින් thin-layer models **3ක්** (හෝ 4ක්) fit කිරීම:
  - **Newton**, **Page**, **Henderson–Pabis** *(+ Modified Page optional)*
- Model fit metrics (`R²`, `RMSE`, `MAE`) සහ residual points ගණනය කර හොඳම model එක තෝරා ප්‍රස්ථාරගත කිරීම.
- තෝරාගත් මැෂිමේ `max_temp_c` සහ ආහාරයේ ආරක්ෂිත උෂ්ණත්වය අනුව සරල **3-Stage Machine Drying Schedule** එකක් (Stage 1: Gentle Warm-up, Stage 2: Main Drying, Stage 3: Energy-Saving Finish) ජනනය කර `kinetics_model_runs` වගුවේ save කිරීම.
- *(අමතර bonus දත්තය: `rated_power_kw × total_hours × electricity_rate_lkr_per_kwh` භාවිතයෙන් සරල ඇස්තමේන්තුගත විදුලි පිරිවැය `LKR` වලින් පෙන්වීම!)*

---

## 7. සරල PostgreSQL Schema (වගු 8–9ක් පමණයි — `db/init.sql`)

```text
1. users                (id, email, password_hash, full_name, role ['OPERATOR'|'OWNER_ADMIN'], created_at)
2. machine_profiles     (id, name, dryer_type, tray_count, max_temp_c, rated_power_kw, electricity_rate_lkr_per_kwh)
3. food_profiles        (id, name, category, target_aw_max, max_safe_temp_c)
4. food_batches         (id, batch_code, food_profile_id, machine_id, status, batch_weight_kg, qr_token, created_by, created_at)
5. drying_observations  (id, batch_id, time_min, moisture_ratio, weight_g, temp_c)
6. kinetics_model_runs  (id, batch_id, best_model, params_jsonb, r2, rmse, mae, schedule_jsonb, est_cost_lkr, created_at)
7. batch_ccp_logs       (id, batch_id, measured_aw, measured_temp_c, limit_aw, is_compliant, recorded_by, created_at)
8. corrective_actions   (id, batch_id, ccp_log_id, action_taken, retest_aw, submitted_by, approved_by, status, created_at)
9. audit_events         (id, correlation_id, actor_email, actor_role, event_type, batch_id, summary, created_at)
```
*(Stretch Goal A/B කරනවා නම් පමණක් පසුව `shelf_life_simulations` වගේ වගු 1–2ක් එකතු කරන්න.)*

---

## 8. REST API Endpoints (Minimal & Clean)

**Frontend → Spring Boot (`core-api`):**
- `POST /api/v1/auth/login` · `POST /api/v1/auth/register` *(Admin creates OPERATOR)*
- `GET/POST/PUT /api/v1/machines` *(PUT/POST: `OWNER_ADMIN` only)*
- `GET/POST/PUT /api/v1/foods` *(PUT/POST: `OWNER_ADMIN` only)*
- `GET/POST /api/v1/batches` · `GET /api/v1/batches/{id}`
- `POST /api/v1/batches/{id}/kinetics/fit` *(CSV upload හෝ preset → calls FastAPI)*
- `POST /api/v1/batches/{id}/ccp-check` *(Auto-`HOLD` on breach)*
- `POST /api/v1/batches/{id}/corrective-actions` *(`OPERATOR`)*
- `POST /api/v1/batches/{id}/approve` *(`OWNER_ADMIN` only — `HOLD` → `PASSED`/`REJECTED`)*
- `GET /api/v1/audit-events` *(`OWNER_ADMIN`)*
- `GET /api/v1/public/trace/{qrToken}` *(Public QR page)*

**Spring Boot → Python FastAPI (`ml-engine`):**
- `GET /health`
- `POST /ml/kinetics/fit` *(Thin-layer curve fit + `R²`/`RMSE`/`MAE` + residuals + 3-stage schedule)*

---

## 9. බය හිතෙන්නේ නැති කුඩා Folder Structure එක (~files 25–30)

```text
dehydration-mvp/
├── apps/
│   └── web/
│       ├── package.json
│       └── src/
│           ├── api/client.ts                    # Axios + JWT + all API functions
│           ├── context/AuthContext.tsx          # Role state & login/logout
│           ├── components/
│           │   ├── Layout.tsx                   # Sidebar + Topbar + Batch Stepper
│           │   └── KineticsChart.tsx            # Recharts MR curve & Residuals
│           └── pages/
│               ├── LoginPage.tsx
│               ├── DashboardPage.tsx            # Batch list & KPIs
│               ├── ProfilesPage.tsx             # Machines & Foods (OWNER_ADMIN edit)
│               ├── BatchDetailPage.tsx          # Unified Hub: Kinetics + CCP + CA + Print
│               ├── AuditLogPage.tsx             # OWNER_ADMIN immutable audit viewer
│               └── PublicTracePage.tsx          # QR scan public page (/trace/:token)
├── services/
│   ├── core-api/
│   │   ├── pom.xml
│   │   └── src/main/java/com/dehydratwin/
│   │       ├── common/                          # ApiResponse, ErrorResponse, BusinessException, GlobalExceptionHandler, CorrelationIdFilter
│   │       ├── config/                          # SecurityConfig, JwtFilter, CorsConfig, RestClientConfig
│   │       ├── auth/                            # User, AuthController, AuthService
│   │       ├── profile/                         # MachineProfile, FoodProfile, ProfileController, ProfileService
│   │       ├── batch/                           # FoodBatch, BatchController, BatchService
│   │       ├── kinetics/                        # KineticsModelRun, KineticsController, KineticsService
│   │       └── haccp/                           # CcpLog, CorrectiveAction, AuditEvent, HaccpController, HaccpService
│   └── ml-engine/
│       ├── requirements.txt                     # fastapi, uvicorn, scipy, numpy, pandas
│       └── app/
│           ├── main.py                          # FastAPI app + /health + POST /ml/kinetics/fit
│           ├── kinetics_models.py               # Newton, Page, Henderson-Pabis + curve_fit + metrics
│           └── schedule.py                      # Simple 3-stage machine schedule + LKR estimate
├── db/
│   └── init.sql                                 # 9 tables + seed data (2 users, 2 machines, 3 foods)
├── datasets/                                    # Ginger, Beetroot, Oyster Mushroom sample CSVs
├── docker-compose.yml                           # postgres + ml-engine + core-api + web
├── .env.example
└── README.md                                    # Screenshots, architecture diagram, live link, citations
```

---

## 10. සති 5ක Realistic Roadmap (2nd-Year Student Schedule)

| සතිය | ඉලක්කය | අවසානයේ තිබිය යුතු දේ (Deliverable) |
| :--- | :--- | :--- |
| **Week 1** | **Setup + Database + Auth** | Repo setup, `docker-compose.yml` (PostgreSQL), `db/init.sql` (seed data සමඟ), Spring Boot JWT Login + RBAC (`OPERATOR` vs `OWNER_ADMIN`), `ApiResponse<T>` / `GlobalExceptionHandler` |
| **Week 2** | **Profiles + Batch + HACCP Core** | Machine & Food CRUD, Batch lifecycle (`PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD`), CCP auto-`HOLD`, Corrective Action + `OWNER_ADMIN` approval, `audit_events` logging |
| **Week 3** | **Python FastAPI Kinetics Service** | Mendeley CSV දත්ත සූදානම් කිරීම, `scipy.optimize.curve_fit` (Newton, Page, Henderson–Pabis), `R²`/`RMSE`/`MAE` + residuals, 3-stage schedule logic, Spring Boot → FastAPI REST bridge |
| **Week 4** | **React UI + Charts + QR Print** | Login, Dashboard, Profiles, Batch Detail (CSV upload + Recharts Drying Curve + Residuals + CCP form + Print/QR certificate), Audit Log page, Public `/trace/:token` page |
| **Week 5** | **Testing + Deploy + Portfolio Polish** | 5–6 unit tests (state machine + CCP guard + SciPy fit), Live deploy, clean `README.md` (screenshots + architecture diagram + dataset DOIs + scientific limitations) |

---

## 11. කාලය ඉතිරි වුණොත් පමණක් — Stretch Goals (Optional)

Core MVP එක **Live Deploy කළාට පස්සේ** විතරක්:
- **Stretch A (~සතිය 1) — Mini Module #3:** `POST /ml/isotherm/fit` (`mGAB` model එක විතරක්) + `POST /ml/shelf-life/simulate` (LDPE vs Metallized BOPP vs Al-Foil `WVTR` සංසන්දනය).
- **Stretch B (~සති 1–2) — Mini Module #2:** සරල Virtual Machine Dryer simulator page එකක් (Chamber Temp vs Setpoint, RH%, `LKR/kWh` counter, සහ `Heater Drop` / `Stuck Damper` buttons 2ක්).

---

## 12. Internship Interview එකේදී ඔබට විශ්වාසයෙන් කතා කළ හැකි කරුණු

මේ project එක ඉවර වුණාම ඔබේ CV එකේ / Interview එකේ මේ දේවල් **100%ක් තේරුම් අරගෙන** කියන්න පුළුවන්:
1. *"මම Spring Boot වල **JWT + RBAC** හරහා `OPERATOR` කෙනෙකුට `HOLD` batch එකක් `PASSED` කරන්න බැරි විදිහට `403 Forbidden` business rule එක enforce කළා."*
2. *"මම Java Backend එක සහ Python Scientific Service එක (`FastAPI` + `SciPy`) REST හරහා connect කරලා **polyglot architecture** එකක් හැදුවා."*
3. *"මම `ddl-auto: validate`, `GlobalExceptionHandler`, unified `ApiResponse<T>`, සහ `audit_events` append-only trail වගේ production patterns භාවිත කළා."*
4. *"මම නිකන් mock charts දානවා වෙනුවට **Mendeley public scientific datasets** අරගෙන nonlinear curve fitting (`R²`, `RMSE`, `MAE`) සහ real food safety thresholds ($a_w < 0.60$) භාවිත කළා."*

---

## 13. මීළඟ පියවර
මෙම සරල කළ `project plan.md` සැලැස්මට ඔබ කැමති නම්, අපි **Week 1** වලින්ම පටන් ගමු:
1. `docker-compose.yml` සහ `.env.example`
2. `db/init.sql` (වගු 9 + demo seed data)
3. මුලින්ම **FastAPI** හෝ **Spring Boot** starter code එක.
