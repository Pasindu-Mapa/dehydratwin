# Week 4 Implementation Plan
## React Frontend UI, Recharts Drying Kinetics, QR Traceability & Printable Compliance Certificate (`dehydratwin`)

| කොටස | විස්තරය |
| :--- | :--- |
| **සතිය** | Week 4 of 5 (Full-Stack Web UI & End-to-End Integration) |
| **ප්‍රධාන ඉලක්කය** | `apps/web` (React + Vite + TypeScript + Tailwind CSS + Recharts + Axios + `qrcode.react`) — Login, Dashboard, Profiles, Unified Batch Detail Hub, Kinetics & Residual Charts, HACCP Forms, Printable A4 Certificate, Admin Audit Log & Public `/trace/:qrToken` Page |
| **අදාළ SRS Requirements** | `FR-01` – `FR-12` (UI side) · `NFR-05` (Scientific Transparency), `NFR-08` (Usability & Print CSS) · `TC-07` (Full E2E UAT) |
| **ඇස්තමේන්තුගත කාලය** | දින 7ක් (දිනකට ~පැය 1.5 – 2.5) |
| **පූර්ව අවශ්‍යතාව** | [week 1.md](./week%201.md), [week 2.md](./week%202.md) & [week 3.md](./week%203.md) 100% Complete (`postgres:5432`, `ml-engine:8000`, `core-api:8080` working) |
| **ආශ්‍රිත ලේඛන** | [project plan.md](../2.ReadMe/project%20plan.md) · [SRS_and_Business_Report.md](../docs/SRS_and_Business_Report.md) |

---

## 1. Week 4 අවසානයේ අනිවාර්යයෙන් තිබිය යුතු දේ (Exit Criteria)

සතිය 4 අවසාන වන විට browser එකෙන් සම්පූර්ණ full-stack journey එක (`TC-07`) error නැතුව වැඩ කළ යුතුයි:
1. **Auth & Role-Aware Shell:** JWT Login, `localStorage` session persistence + `/api/v1/auth/me` hydration, Protected Routes, role badge (`OPERATOR` / `OWNER_ADMIN`), සහ `401` expiry redirect.
2. **Dashboard & Batch Creation:** KPI summary cards (Total, Drying, Hold, Passed), status filter tabs, batch table, සහ New Batch modal.
3. **Machine & Food Profiles UI:** `OPERATOR` ට read-only; `OWNER_ADMIN` ට Create/Edit + server `fieldErrors` display (සහ optional "Register Operator" modal).
4. **Unified Batch Detail Hub (`/batches/:id`):**
   - Visual **Batch Lifecycle Stepper** (`PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD` / `REJECTED`).
   - **Kinetics Optimizer Panel:** Preset dropdown (*Ginger*, *Beetroot*, *Oyster Mushroom* with DOI & `SYNTHETIC_CALIBRATED_DEMO` provenance badge) **OR** CSV upload → **Recharts Drying Curve** + **Residual Plot** + 4-model comparison table (`R²`, `RMSE`, `MAE`) + 3-stage schedule ($T_{\text{cap}}$) + `LKR` cost estimate + scientific disclaimer.
   - **HACCP Panel:** CCP $a_w$ Check (auto-`HOLD` warning), Corrective Action submit + `retest_aw`, `OWNER_ADMIN`-only Approve/Reject buttons.
   - **QR Code + Print Certificate:** `QRCodeSVG` link to `/trace/:qrToken` + clean A4 `@media print` certificate (`window.print()`).
5. **Admin Audit Log (`/audit`):** `OWNER_ADMIN` only immutable log table with `batchId` & `eventType` filters + `correlationId` display.
6. **Public QR Traceability Page (`/trace/:qrToken`):** Unauthenticated, mobile-friendly compliance card (zero emails, hashes, or internal costs) + clean `404` state.
7. **Production Build Clean:** `npm run build` (`tsc` + Vite bundle) zero errors / TypeScript failures + GitHub push.

> **Week 4 Scope Rule:** Heavy UI component suites (e.g., MUI, Ant Design) හෝ Redux/Zustand දාන්න එපා — clean **React Context + Tailwind CSS + Recharts + Axios** හොඳටම ඇති! Stretch Goals (`mGAB` / Virtual Dryer simulator) Week 5 live deploy එකෙන් පස්සේ විතරක්.

---

## 2. මුලින්ම Tool Check කරගන්න (Prerequisites)

```powershell
node -v     # Node.js 18+ or 20+ LTS (or 22 LTS)
npm -v      # npm 9+
```

*(Node.js නැත්නම් nodejs.org වෙතින් LTS version එක install කරගන්න. Backend CORS දැනටමත් `http://localhost:5173` allow කරලා තියෙනවා — `CorsConfig.java`!)*

---

## 3. Week 4 Folder Structure (`apps/web/`)

```text
apps/web/
├── .env.example                            # VITE_API_BASE_URL=http://localhost:8080
├── .env                                    # Local copy (ignored by Git)
├── index.html
├── package.json
├── tsconfig.json
├── vite.config.ts
└── src/
    ├── main.tsx
    ├── index.css                           # Tailwind directives + @media print rules
    ├── App.tsx                             # React Router routes + Role guards
    ├── types/
    │   └── api.ts                          # Exact TS interfaces matching Spring Boot DTOs
    ├── api/
    │   └── client.ts                       # Axios instance, JWT interceptor, error helper & API calls
    ├── context/
    │   └── AuthContext.tsx                 # login, logout, user, isAdmin, loading
    ├── components/
    │   ├── Layout.tsx                      # Sidebar + Topbar + Role Badge (print:hidden)
    │   ├── ProtectedRoute.tsx              # Auth + optional OWNER_ADMIN guard
    │   ├── StatusBadge.tsx                 # Consistent color pills for BatchStatus
    │   ├── BatchStepper.tsx                # Visual PLANNED -> DRYING -> QA_CHECK -> PASSED/HOLD
    │   ├── KineticsChart.tsx               # Recharts Drying Curve (MR) + Residual Plot
    │   └── PrintableCertificate.tsx        # Clean A4 compliance certificate (window.print())
    └── pages/
        ├── LoginPage.tsx                   # Login form + Local Demo credentials hint
        ├── DashboardPage.tsx               # KPI cards, status filter, New Batch modal
        ├── ProfilesPage.tsx                # Machines & Foods CRUD + Register Operator modal
        ├── BatchDetailPage.tsx             # Unified Hub: Kinetics + CCP + CA + Approve + QR + Print
        ├── AuditLogPage.tsx                # OWNER_ADMIN immutable audit viewer
        └── PublicTracePage.tsx             # Public QR verification page (/trace/:qrToken)
```

---

## 4. Exact Backend API Contract Reference (Week 1–3 Matches)

| Frontend Action | Method & Path | Payload / Key Response Fields |
| :--- | :--- | :--- |
| Login | `POST /api/v1/auth/login` | `{ email, password }` → `data: { accessToken, tokenType, expiresInMs, user }` |
| Current User | `GET /api/v1/auth/me` | `data: { id, email, fullName, role, createdAt }` |
| Register User *(Admin)* | `POST /api/v1/auth/register` | `{ email, password, fullName, role }` → `201` |
| Machines | `GET/POST /api/v1/machines`, `PUT /api/v1/machines/{id}` | `{ name, dryerType, trayCount, maxTempC, ratedPowerKw, electricityRateLkrPerKwh }` |
| Foods | `GET/POST /api/v1/foods`, `PUT /api/v1/foods/{id}` | `{ name, category, targetAwMax, maxSafeTempC }` |
| Batches | `GET /api/v1/batches?status=`, `POST /api/v1/batches` | `{ foodProfileId, machineId, batchWeightKg }` |
| Batch Detail | `GET /api/v1/batches/{id}` | `kineticsRuns[]`, `ccpLogs[]`, `correctiveActions[]`, `auditEvents[]` |
| Manual Status | `PATCH /api/v1/batches/{id}/status` | `{ status: "DRYING" \| "QA_CHECK" }` |
| Kinetics Presets | `GET /api/v1/kinetics/presets` | `{ key, label, commodity, referenceDoi, provenance, filename }[]` |
| Fit Kinetics | `POST /api/v1/batches/{id}/kinetics/fit` | `multipart/form-data`: `preset` OR `file`, optional `targetMr` → `201` |
| Kinetics History | `GET /api/v1/batches/{id}/kinetics` | `{ observations[], runs[] }` |
| CCP Check | `POST /api/v1/batches/{id}/ccp-check` | `{ measuredAw, measuredTempC? }` → `resultingBatchStatus` (`PASSED` or `HOLD`) |
| Corrective Action | `POST /api/v1/batches/{id}/corrective-actions` | `{ ccpLogId?, actionTaken, retestAw? }` → `201` |
| Admin Approve | `POST /api/v1/batches/{id}/approve` | `{ decision: "PASSED" \| "REJECTED", correctiveActionId? }` |
| Audit Events *(Admin)* | `GET /api/v1/audit-events?batchId=&eventType=` | `{ id, correlationId, actorEmail, actorRole, eventType, batchId, summary, createdAt }[]` |
| Public QR *(No Auth)* | `GET /api/v1/public/trace/{qrToken}` | Safe subset only (no email/hash/cost) + `disclaimer` |

---

## 5. Day-by-Day Implementation Plan (Days 1–7)

### Day 1 — Project Init, TypeScript API Types & Axios Client

1. **Scaffold (`apps/web/`):**
   ```powershell
   cd apps/web
   npm create vite@latest . -- --template react-ts
   npm install axios react-router-dom recharts qrcode.react lucide-react
   npm install -D tailwindcss postcss autoprefixer
   ```
   *(Tailwind v3 නම් `npx tailwindcss init -p`; v4 නම් `@tailwindcss/vite` plugin use කරන්න — installed version එක check කරලා clean config කරන්න!)*
2. **`.env.example` & `.env`:**
   ```env
   VITE_API_BASE_URL=http://localhost:8080
   ```
3. **`src/types/api.ts`:**
   - Exact TypeScript interfaces for `ApiResponse<T>`, `ErrorResponse`, `Role`, `BatchStatus`, `UserResponse`, `MachineProfile`, `FoodProfile`, `BatchSummary`, `BatchDetail`, `PresetDatasetInfo`, `KineticsRun`, `ResidualPoint`, `CurvePoint`, `ModelFitResult`, `DryingSchedule`, `CcpLog`, `CorrectiveAction`, `AuditEvent`, `PublicTrace`.
4. **`src/api/client.ts`:**
   - Axios instance with `baseURL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080"`.
   - **Request interceptor:** Attach `Authorization: Bearer <token>` from `localStorage` (skip attaching for `/api/v1/public/trace/`).
   - **Response interceptor:** On `401` for authenticated endpoints (excluding `/auth/login`!), clear stored token and trigger logout/redirect to `/login`.
   - Helper `extractApiError(err)` returning `{ message, errorCode, fieldErrors, correlationId, status }` so every form shows clean Spring Boot errors + traceable `correlationId`!
   - Typed API functions grouped neatly: `authApi`, `profileApi`, `batchApi`, `kineticsApi`, `haccpApi`, `auditApi`, `publicTraceApi`.

**Day 1 Done නම්:** `npm run dev` boots on `http://localhost:5173`, `npx tsc --noEmit` passes with zero errors.

---

### Day 2 — `AuthContext`, Route Guards, Shell Layout & Login Page

1. **`AuthContext.tsx`:**
   - On mount, if token exists in `localStorage`, call `GET /api/v1/auth/me` to restore user & verify token validity.
   - Expose `{ user, token, isAuthenticated, isAdmin, isLoading, login, logout }`.
2. **`ProtectedRoute.tsx`:**
   - Wait for `isLoading`, redirect unauthenticated users to `/login`.
   - If `requireAdmin` prop set and `!isAdmin`, show a clean `403 Access Restricted` card with link back to Dashboard.
3. **`StatusBadge.tsx` & `BatchStepper.tsx`:**
   - Color-coded accessible pills (`PLANNED` slate, `DRYING` blue, `QA_CHECK` indigo, `HOLD` amber, `PASSED` emerald, `REJECTED` rose).
   - Visual horizontal stepper showing current lifecycle progress (highlighting `HOLD` deviation branch when applicable!).
4. **`Layout.tsx`:**
   - Clean industrial-lab light theme (crisp white cards, slate borders, emerald/teal primary accent, amber HACCP warnings).
   - Sidebar links: **Dashboard** (`/`), **Profiles** (`/profiles`), **Audit Log** (`/audit` — visible only to `OWNER_ADMIN`), User role chip + Logout button.
   - Topbar + mobile menu toggle; **wrap shell chrome with `print:hidden`** so printed certificates look spotless!
5. **`LoginPage.tsx`:**
   - Email/password form with inline validation, error banner (showing `correlationId`), loading spinner.
   - Small collapsible/clean **"Local Demo Accounts"** info box (`admin@dehydratwin.local` / `Admin@123`, `operator@dehydratwin.local` / `Operator@123`) clearly marked *For local evaluation only*.

**Day 2 Done නම්:** Logging in as `OPERATOR` vs `OWNER_ADMIN` persists across refresh and correctly gates `/audit`.

---

### Day 3 — Dashboard Page & Batch Creation (`DashboardPage.tsx`)

1. **KPI Summary Cards (4):**
   - Total Batches · Currently Drying (`DRYING`) · Action Required (`HOLD`, amber highlight) · Released (`PASSED`, emerald).
2. **Status Filter Tabs:** `ALL`, `PLANNED`, `DRYING`, `QA_CHECK`, `HOLD`, `PASSED`, `REJECTED` (calls `GET /api/v1/batches?status=` or filters cleanly).
3. **Batches Table:**
   - Columns: `Batch Code`, `Commodity`, `Dryer`, `Weight (kg)`, `Target aw`, `Status` (`StatusBadge`), `Created`, `Actions` (`Open Hub` → `/batches/:id`, `Public QR` → `/trace/:qrToken`).
   - Empty state with friendly "Create your first batch" CTA.
4. **"New Batch" Modal:**
   - Loads `machines` & `foods` dropdowns, shows selected food's `targetAwMax` & `maxSafeTempC` + machine's `maxTempC` and computed $T_{\text{cap}}$ preview right in the modal!
   - Weight input (`> 0`), submits `POST /api/v1/batches`, navigates straight to `/batches/{newId}`!

**Day 3 Done නම්:** Creating a batch opens `/batches/{id}` in `PLANNED` status and Dashboard KPIs/filters reflect live PostgreSQL rows.

---

### Day 4 — Machine & Food Profiles Page (`ProfilesPage.tsx`)

1. **Tabs:** `Machine Profiles` · `Food Safety Profiles` · *(optional `Users` tab for `OWNER_ADMIN` only to register new `OPERATOR` accounts via `POST /api/v1/auth/register`)*.
2. **Role Behavior:**
   - `OPERATOR`: Clean read-only table + subtle info banner (`"Read-only view — only OWNER_ADMIN can modify profiles or critical aw limits."`).
   - `OWNER_ADMIN`: `+ Add Machine` / `+ Add Food` buttons + `Edit` buttons opening clean modals.
3. **Validation & Feedback:**
   - Map backend `fieldErrors` directly below each input field (e.g., `targetAwMax` must be strictly in `(0, 1)`).
   - Handle `409 MACHINE_NAME_EXISTS` / `FOOD_NAME_EXISTS` cleanly.
   - Show toast/banner confirmation noting changes are written to immutable `audit_events`.

**Day 4 Done නම්:** `OWNER_ADMIN` creates/edits machines & foods seamlessly; `OPERATOR` sees read-only data with zero write buttons.

---

### Day 5 — Unified Batch Detail Hub (Part A: Kinetics & Recharts)

Inside `BatchDetailPage.tsx` + `KineticsChart.tsx`:

1. **Header Strip:** Batch code, `StatusBadge`, `BatchStepper`, food/machine/weight chips, `Print Certificate` button (`window.print()`), and manual lifecycle action button:
   - `PLANNED` → **`Start Drying Cycle`** (`PATCH /status` → `DRYING`)
   - `DRYING` → **`Move to QA Check`** (`PATCH /status` → `QA_CHECK`)
2. **Kinetics Optimizer Card (Disabled/locked cleanly on terminal `PASSED`/`REJECTED` batches):**
   - Toggle: **Preset Dataset** (`ginger`, `beetroot`, `oyster_mushroom` — display `referenceDoi` + visible **`SYNTHETIC_CALIBRATED_DEMO` provenance badge**!) **OR** **Upload CSV** (`time_min`, `moisture_ratio` or `weight_g`, optional `temp_c`).
   - Optional `targetMr` input (default `0.10`).
   - Calls `POST /api/v1/batches/{id}/kinetics/fit` using `FormData` (**do NOT manually set `Content-Type` header in Axios**!).
   - Graceful **`503 ML_ENGINE_UNAVAILABLE`** alert banner if FastAPI is stopped (stating core HACCP actions remain available!).
3. **Recharts Visualizations (`KineticsChart.tsx`):**
   - **Chart 1 — Drying Kinetics Curve (`ComposedChart`, explicit `h-72` container!):**
     - `Line` for smooth `fittedCurve` (`predictedMr` vs `timeMin`)
     - `Scatter` / dots for observed data points (`residuals[].observedMr`)
     - Axis labels (`Time (min)`, `Moisture Ratio (MR)`), interactive tooltip, legend.
   - **Chart 2 — Residual Plot (`ComposedChart` / `BarChart` with `<ReferenceLine y={0} />`):**
     - Displays `residual = observedMr - predictedMr` vs `timeMin` so evaluators immediately see fit bias/quality!
4. **Metrics, Model Comparison & Schedule Cards:**
   - KPI strip: **Best Model**, **`R²`**, **`RMSE`**, **`MAE`**, **Est. Electricity Cost (`LKR`)**.
   - Model Comparison Table (`Newton`, `Page`, `Henderson–Pabis`, `Modified Page`) highlighting winning model & showing convergence status/errors.
   - **3-Stage Machine Drying Schedule:** 3 crisp cards (*Gentle Warm-up*, *Main Drying*, *Energy-Saving Finish*) showing duration, target °C, purpose, and $T_{\text{cap}}$ badge.
   - Visible **Scientific Honesty Disclaimer Banner** (`schedule.disclaimer` — `"MR ≠ Water Activity (aw)"`).

**Day 5 Done නම්:** Uploading a CSV or running `ginger`/`beetroot`/`oyster_mushroom` renders crisp drying curve, residual plot, 4-model table, 3-stage schedule, and `LKR` estimate.

---

### Day 6 — Batch Hub (Part B: HACCP, Print Certificate), Audit Log & Public QR

1. **HACCP Food-Safety Panel (inside `BatchDetailPage.tsx`):**
   - **CCP $a_w$ Check Form** (active in `QA_CHECK`):
     - Inputs: `measuredAw` (step `0.001`), optional `measuredTempC`.
     - Displays active critical limit (`<= {foodProfile.targetAwMax}`).
     - Amber notice: *"Entering aw above limit automatically transitions batch to HOLD."*
   - **Corrective Action Form** (active in `HOLD`):
     - Inputs: `actionTaken` textarea, `retestAw` numeric (with live green/amber indicator vs `limitAw`).
   - **`OWNER_ADMIN` Disposition Panel** (active in `HOLD` with `SUBMITTED` CA):
     - `OWNER_ADMIN`: **`Approve → PASSED`** & **`Reject → REJECTED`** buttons (shows clear `409` message if `retestAw` missing or exceeds `limitAw`).
     - `OPERATOR`: Locked info card (`"Admin approval required to release or reject a HOLD batch."`).
   - **CCP Logs & Corrective Actions History Lists** (clean compact tables).
2. **QR Traceability Card:**
   - Renders **`<QRCodeSVG value={publicUrl} size={140} />`** (`qrcode.react`) where `publicUrl = ${window.location.origin}/trace/${batch.qrToken}`.
   - Buttons: **Copy Public Link** & **Open Trace Page** (`/trace/${batch.qrToken}`).
3. **Printable Compliance Certificate (`PrintableCertificate.tsx`):**
   - Hidden on screen (`hidden print:block`), visible cleanly when clicking **`Print / Save PDF`** (`window.print()`).
   - Includes: Header, Batch Code, Commodity, Dryer, Final Status Badge, Kinetics Summary (`bestModel`, `R²`, `RMSE`, 3-Stage Schedule, `LKR` estimate), CCP $a_w$ Verification Table, Corrective Action / Approval Record, QR Code, Disclaimer, and Signature lines.
   - Add `@page { size: A4; margin: 14mm; }` and `print-color-adjust: exact` in `index.css`.
4. **`AuditLogPage.tsx` (`/audit` — `OWNER_ADMIN` only):**
   - Filters: `batchId` input, `eventType` dropdown/input (`BATCH_CREATED`, `CCP_BREACH_HOLD`, `BATCH_APPROVED`, `KINETICS_MODEL_FIT_RUN`, etc.).
   - Table: Timestamp, Event Type badge, Batch ID link, Actor Email & Role, `correlationId` (monospace), Summary.
   - Append-only immutability notice badge.
5. **`PublicTracePage.tsx` (`/trace/:qrToken` — No Auth!):**
   - Clean, mobile-first public card (looks great when scanned on a phone!).
   - Prominent status banner (`PASSED` emerald / `HOLD` amber / `REJECTED` rose / `DRYING` blue).
   - Displays *only* safe `PublicTraceResponse` fields (`batchCode`, `foodName`, `machineName`, `targetAwMax`, `latestMeasuredAw`, `isCompliant`, `correctiveActionCompleted`, `disclaimer`).
   - Invalid token → clean `404 Batch Not Found` card.

**Day 6 Done නම්:** Full HACCP flow, QR scan page, Print-to-PDF certificate, and Admin Audit Log all work cleanly.

---

### Day 7 — Build Verification, Full E2E UAT (`TC-07`) & GitHub Push

1. **Type-check & Production Build:**
   ```powershell
   cd apps/web
   npx tsc --noEmit
   npm run build
   ```
2. **Full Manual End-to-End UAT (`TC-07` — 3 services live: `:5432`, `:8000`, `:8080`, `:5173`):**
   - [ ] Login as `OPERATOR` → create batch (*Ginger* on *Dryer A*) → verify `PLANNED`
   - [ ] Advance `PLANNED → DRYING` → run `ginger` preset → verify Recharts curve, residual plot, 4-model table, 3-stage schedule & `LKR` cost
   - [ ] Upload custom `weight_g`-only CSV → verify `DERIVED_FROM_WEIGHT` badge
   - [ ] Advance `DRYING → QA_CHECK` → submit breaching `measuredAw = 0.72` → verify instant auto-`HOLD`
   - [ ] Verify `OPERATOR` cannot approve (`HOLD` locked) & cannot access `/audit` or edit `/profiles`
   - [ ] Submit Corrective Action (`retestAw = 0.56`)
   - [ ] Logout → login as `OWNER_ADMIN` → approve `HOLD → PASSED`
   - [ ] Open `/audit` → confirm full chronological trail with `correlationId`
   - [ ] Open `/trace/:qrToken` in **Incognito window** (no login!) → verify safe fields only (no email/cost!)
   - [ ] Click **Print / Save PDF** → verify clean A4 certificate preview with sidebar/forms hidden!
3. **Update Checklist, Commit & Push to GitHub:**
   - Remove `apps/web/.gitkeep` if still present.
   - Commit & `git push origin main` (`feat: complete week 4 react ui, recharts kinetics, qr traceability and print certificate`).

---

## 6. Common Pitfalls & Troubleshooting

| ගැටලුව | හේතුව | විසඳුම |
| :--- | :--- | :--- |
| **CSV upload fails with `400` / missing boundary** | Axios request එකට manual `'Content-Type': 'multipart/form-data'` set කිරීම. | Manual header අයින් කරන්න — `FormData` pass කළාම browser/Axios auto-adds boundary! |
| **Recharts chart invisible (`0px` height)** | `<ResponsiveContainer width="100%" height="100%">` parent එකට fixed height නැති වීම. | Parent `<div>` එකට explicit height දාන්න (`className="h-72 w-full"`). |
| **Login wrong password redirects/flashes page** | Axios `401` interceptor එක `/api/v1/auth/login` response එකත් auto-redirect කිරීම. | Interceptor එකේ `!error.config?.url?.includes('/auth/login')` check කරන්න. |
| **Print PDF looks messy / shows sidebar** | Missing print visibility classes. | Shell chrome (`Layout`), buttons, forms වලට `print:hidden` සහ `PrintableCertificate` එකට `hidden print:block` දාන්න. |
| **`/trace/:token` direct reload `404` on cloud deploy** | SPA client-side routing rewrite missing in Week 5 hosting. | Week 5 deploy එකේ SPA fallback rule (`/* -> /index.html`) මතක ඇතුව add කරන්න (Vite dev server එකේ auto වැඩ). |
| **Stale `localStorage` JWT after DB reset** | Old token references deleted user ID. | `401` interceptor + `/auth/me` error catch එකෙන් `localStorage.removeItem('token')` කරන්න. |

---

## 7. Week 4 Completion Checklist

- [x] `apps/web` scaffolded (React + Vite + TypeScript + Tailwind CSS + Recharts + Axios + `qrcode.react`)
- [x] `src/types/api.ts` & `src/api/client.ts` (JWT interceptor, `401` guard, `extractApiError` with `correlationId`)
- [x] `AuthContext`, `ProtectedRoute`, `Layout` (`print:hidden`), `StatusBadge`, `BatchStepper`, `LoginPage`
- [x] `DashboardPage` (KPIs, status filter, table, New Batch modal with $T_{\text{cap}}$ preview)
- [x] `ProfilesPage` (`OPERATOR` read-only, `OWNER_ADMIN` CRUD + `fieldErrors` + Register User tab)
- [x] `BatchDetailPage` + `KineticsChart` (preset DOI/provenance badge, CSV upload, Drying Curve & Residual Plot, 4-model table, 3-stage schedule, `LKR` cost, `503` resilience banner)
- [x] HACCP panel (CCP $a_w$ auto-`HOLD`, CA + `retest_aw`, `OWNER_ADMIN` Approve/Reject)
- [x] `QRCodeSVG` + `PrintableCertificate` (`window.print()` A4 layout)
- [x] `AuditLogPage` (`OWNER_ADMIN` only with filters) & `PublicTracePage` (`/trace/:qrToken`, privacy-safe)
- [x] `npx tsc --noEmit` + `npm run build` pass + live Vite/CORS/`TC-07` API E2E verified *(manual Chrome visual click-through & Print PDF preview ready at `http://localhost:5173`)*
- [x] Week 4 changes committed & pushed to GitHub (`origin/main`)

---

## 8. Week 4 එකෙන් Internship Interview එකේදී කතා කරන්න පුළුවන් කරුණු

1. *"මම **role-aware React UI** එකක් හැදුවා (`OPERATOR` vs `OWNER_ADMIN`), හැබැයි security එක UI hide කිරීම මත විතරක් trust නොකර Spring Boot RBAC (`403`) වලින් backend enforce කළා."*
2. *"මම **Recharts `ComposedChart`** භාවිත කරලා raw drying observations, smooth SciPy fitted curve, සහ **residual plot (`y=0` reference line)** එකට render කරලා model fit quality visually explain කළා."*
3. *"මම heavy server-side PDF libraries වෙනුවට clean **`@media print` A4 Compliance Certificate** (`window.print()`) + **`QRCodeSVG`** public `/trace/:qrToken` page එකක් හදලා pragmatic engineering choice එකක් ගත්තා."*
4. *"මම preset datasets වලට `SYNTHETIC_CALIBRATED_DEMO` provenance badge + Mendeley DOIs + `MR ≠ aw` disclaimer UI එකේම පෙන්වලා **scientific honesty** maintain කළා."*

---

**ඊළඟ සතිය (Week 5 Preview):** Final Testing Polish, `services/core-api/Dockerfile`, `services/ml-engine/Dockerfile`, `apps/web/Dockerfile` + full `docker-compose.yml`, Live Cloud Deployment (with SPA fallback & CORS), Screenshots, Clean Portfolio `README.md` (architecture diagram + live link + DOIs + limitations), සහ Internship Interview Prep!
