# Week 3 Implementation Plan
## Python FastAPI + SciPy Drying Kinetics Engine, Mendeley Datasets & Spring Boot REST Bridge (`dehydratwin`)

| කොටස | විස්තරය |
| :--- | :--- |
| **සතිය** | Week 3 of 5 (Scientific Modeling & Polyglot Integration) |
| **ප්‍රධාන ඉලක්කය** | `services/ml-engine` (FastAPI + SciPy) + `datasets/` (Ginger, Beetroot, Oyster Mushroom) + Thin-Layer Curve Fitting (`Newton`, `Page`, `Henderson–Pabis`, optional `Modified Page`) + 3-Stage Drying Schedule & `LKR` Cost + Spring Boot ↔ FastAPI Bridge |
| **අදාළ SRS Requirements** | `FR-06`, `FR-07`, `FR-08` · `NFR-02`, `NFR-03`, `NFR-04`, `NFR-05`, `NFR-06` · Risks `R-01`, `R-02`, `R-05` |
| **ඇස්තමේන්තුගත කාලය** | දින 7ක් (දිනකට ~පැය 1.5 – 2.5) |
| **පූර්ව අවශ්‍යතාව** | [week 1.md](./week%201.md) & [week 2.md](./week%202.md) 100% Complete (`dehydratwin-postgres` healthy, `Python 3.11.9` installed) |
| **ආශ්‍රිත ලේඛන** | [project plan.md](../2.ReadMe/project%20plan.md) · [SRS_and_Business_Report.md](../docs/SRS_and_Business_Report.md) · [init.sql](../db/init.sql) |

---

## 1. Week 3 අවසානයේ අනිවාර්යයෙන් තිබිය යුතු දේ (Exit Criteria)

සතිය 3 අවසාන වන විට පහත දේවල් 100%ක් වැඩ කළ යුතුයි:
1. **`datasets/` Folder:** *Ginger*, *Beetroot*, සහ *Oyster Mushroom* sample CSV files + `datasets/README.md` (exact Mendeley DOIs, column spec, සහ provenance/scientific honesty note).
2. **`services/ml-engine` (FastAPI + SciPy):**
   - `GET /health` → `200 OK`
   - `POST /ml/kinetics/fit` → **Newton**, **Page**, **Henderson–Pabis** *(+ optional Modified Page)* fit කර `R²`, `RMSE`, `MAE`, fitted parameters, predicted points, **residuals**, best-fit selection, **3-stage machine schedule** (strictly bounded by $T_{\text{cap}}$), සහ estimated `LKR` electricity cost return කිරීම.
   - Invalid input / too few rows / all models failing convergence → graceful `422 Unprocessable Entity` (never `500` crash or `NaN`/`Inf` JSON).
3. **Spring Boot ↔ FastAPI Polyglot Bridge (`services/core-api`):**
   - `RestClientConfig` with explicit connect/read timeouts + `X-Correlation-Id` propagation.
   - `ml-engine` down/unreachable වුණොත් clean `503 SERVICE_UNAVAILABLE` JSON error (core HACCP features නොබිඳී දිගටම වැඩ!).
   - `drying_observations` සහ `kinetics_model_runs` (`JSONB` via `@JdbcTypeCode(SqlTypes.JSON)`) PostgreSQL වගු 2ක `ddl-auto: validate` pass වී persist වීම.
   - `GET /api/v1/kinetics/presets`, `POST /api/v1/batches/{id}/kinetics/fit` (preset හෝ CSV upload), `GET /api/v1/batches/{id}/kinetics`, සහ `BatchDetailResponse` හි `kineticsRuns` ලබා දීම.
4. **Automated Tests:** Python `pytest` (`TC-05`, `TC-06` + edge cases) සහ Java `mvn test` (CSV parser, `MlEngineClient` error mapping, `KineticsService` persistence & terminal-state guard) pass වීම.
5. **Live End-to-End Integration Smoke Checks:** Docker PostgreSQL + FastAPI (`:8000`) + Spring Boot (`:8080`) එකට run කර smoke checks 10ම pass වීම.

> **Week 3 Scope Rule:** Heavy ML libraries (`xgboost`, `scikit-learn`, `tensorflow`, `opencv`) දාන්න එපා — `fastapi`, `uvicorn`, `scipy`, `numpy`, `pandas`, `pydantic` විතරයි! `React` UI එක Week 4 එකට තියන්න.

---

## 2. Week 3 එකේදී අලුතින් එකතු වෙන Folder Structure එක

```text
dehydration-mvp/
├── datasets/
│   ├── README.md                                  # Mendeley DOIs, CSV schema & provenance note
│   ├── ginger.csv                                 # Preset key: ginger
│   ├── beetroot.csv                               # Preset key: beetroot
│   └── oyster_mushroom.csv                        # Preset key: oyster_mushroom
├── services/
│   ├── ml-engine/
│   │   ├── requirements.txt                       # fastapi, uvicorn, scipy, numpy, pandas, pydantic, pytest, httpx
│   │   ├── app/
│   │   │   ├── __init__.py
│   │   │   ├── main.py                            # FastAPI app, /health, POST /ml/kinetics/fit, X-Correlation-Id
│   │   │   ├── schemas.py                         # Pydantic v2 request/response contracts
│   │   │   ├── kinetics_models.py                 # Newton, Page, Henderson-Pabis (+ Modified Page), metrics, residuals
│   │   │   └── schedule.py                        # 3-stage schedule (<= T_cap) + LKR cost estimate + disclaimer
│   │   └── tests/
│   │       └── test_kinetics.py                   # TC-05, TC-06, convergence & T_cap safety tests
│   └── core-api/src/
│       ├── main/java/com/dehydratwin/
│       │   ├── config/
│       │   │   └── RestClientConfig.java          # RestClient bean (timeouts + baseUrl = app.ml-engine.base-url)
│       │   ├── common/
│       │   │   └── GlobalExceptionHandler.java    # Update: handle MaxUploadSizeExceededException
│       │   ├── batch/
│       │   │   ├── BatchService.java              # Update: include kineticsRuns in BatchDetailResponse
│       │   │   └── dto/BatchDetailResponse.java   # Update: add List<KineticsModelRunResponse> kineticsRuns
│       │   └── kinetics/
│       │       ├── DryingObservation.java         # Entity -> drying_observations
│       │       ├── KineticsModelRun.java          # Entity -> kinetics_model_runs (JSONB fields!)
│       │       ├── DryingObservationRepository.java
│       │       ├── KineticsModelRunRepository.java
│       │       ├── CsvObservationParser.java      # Strict lightweight CSV parser (handles BOM, bad rows)
│       │       ├── PresetDatasetLoader.java       # Loads ginger/beetroot/oyster_mushroom from datasets/
│       │       ├── MlEngineClient.java            # Calls POST /ml/kinetics/fit + propagates X-Correlation-Id
│       │       ├── KineticsService.java           # Orchestrates validation, ML call, DB save, audit event
│       │       ├── KineticsController.java        # /kinetics/presets, /batches/{id}/kinetics/fit, /batches/{id}/kinetics
│       │       └── dto/
│       │           ├── PresetDatasetInfo.java
│       │           ├── MlKineticsRequest.java
│       │           ├── MlKineticsResponse.java
│       │           ├── KineticsRunResponse.java
│       │           └── DryingObservationDto.java
│       └── test/java/com/dehydratwin/kinetics/
│           ├── CsvObservationParserTest.java
│           └── KineticsServiceTest.java
```

---

## 3. DB Schema Alignment Rules (`db/init.sql` ↔ Week 3 JPA Entities)

| PostgreSQL Column (`init.sql`) | Java Type & Hibernate Annotation |
| :--- | :--- |
| `drying_observations.time_min NUMERIC(10, 4)` | `BigDecimal` + `@Column(precision = 10, scale = 4)` |
| `drying_observations.moisture_ratio NUMERIC(10, 6)` | `BigDecimal` + `@Column(precision = 10, scale = 6)` (nullable) |
| `drying_observations.weight_g NUMERIC(12, 4)` | `BigDecimal` + `@Column(precision = 12, scale = 4)` (nullable) |
| `drying_observations.temp_c NUMERIC(10, 4)` | `BigDecimal` + `@Column(precision = 10, scale = 4)` (nullable) |
| `kinetics_model_runs.params_jsonb JSONB` | `String` + `@JdbcTypeCode(SqlTypes.JSON)` + `@Column(columnDefinition = "jsonb")` |
| `kinetics_model_runs.schedule_jsonb JSONB` | `String` + `@JdbcTypeCode(SqlTypes.JSON)` + `@Column(columnDefinition = "jsonb")` |
| `kinetics_model_runs.r2 / rmse / mae NUMERIC(10, 6)` | `BigDecimal` + `@Column(precision = 10, scale = 6)` |
| `kinetics_model_runs.est_cost_lkr NUMERIC(12, 2)` | `BigDecimal` + `@Column(precision = 12, scale = 2)` |

*(Tip: `paramsJsonb` සහ `scheduleJsonb` entity එකේ `String` හෝ `Map/List` විදිහට `@JdbcTypeCode(SqlTypes.JSON)` සමඟ save කරලා, DTO response එකේ `JsonNode` විදිහට return කළාම Frontend Recharts එකට කෙළින්ම clean JSON objects ලැබෙනවා!)*

---

## 4. Day-by-Day Implementation Plan (Days 1–7)

### Day 1 — `datasets/` Preparation & Python Virtual Environment

1. **Python venv setup (`services/ml-engine` — Windows PowerShell):**
   ```powershell
   cd services/ml-engine
   python -m venv .venv
   .\.venv\Scripts\Activate.ps1
   ```
   *(ExecutionPolicy block වුණොත්: `.\.venv\Scripts\python.exe -m pip install -r requirements.txt` කෙළින්ම run කරන්න — system policy වෙනස් කරන්න ඕන නැහැ!)*
2. **`requirements.txt`:**
   ```txt
   fastapi==0.115.6
   uvicorn[standard]==0.32.1
   scipy==1.14.1
   numpy==2.1.3
   pandas==2.2.3
   pydantic==2.10.3
   pytest==8.3.4
   httpx==0.28.1
   ```
3. **Sample CSV Schema (`datasets/*.csv`):**
   - Columns: `time_min,moisture_ratio,weight_g,temp_c` *(custom uploads වල `moisture_ratio` හෝ `weight_g` දෙකෙන් එකක් අනිවාර්යයි; `temp_c` optional).*
   - Preset keys:
     - `ginger` → `datasets/ginger.csv` (Reference DOI: `10.17632/zkvb73tn79.2`)
     - `beetroot` → `datasets/beetroot.csv` (Reference DOI: `10.17632/zkvb73tn79.2`)
     - `oyster_mushroom` → `datasets/oyster_mushroom.csv` (Reference DOI: `10.17632/y8yrky75b2.1`)
4. **Scientific Honesty Rule (`datasets/README.md`):**
   - Real Mendeley files direct download කරගන්න පුළුවන් නම් ඒවායේ original citation සහ extraction notes `datasets/README.md` එකේ ලියන්න.
   - Network/API block නිසා real Mendeley file download කළ නොහැකි නම්, MVP testing සඳහා **physically realistic synthetic demo CSVs** හදලා **පැහැදිලිව `SYNTHETIC DEMO PLACEHOLDER — replace with raw Mendeley CSV`** කියලා `datasets/README.md` එකේ සහ `presets` API metadata එකේ mark කරන්න! *(කවදාවත් generated data එකක් real lab dataset එකක් කියලා මවාපාන්න එපා!)*

**Day 1 Done නම්:** `services/ml-engine/.venv` packages installed, `datasets/*.csv` + `datasets/README.md` ready.

---

### Day 2 — Thin-Layer Drying Kinetics Engine (`app/kinetics_models.py`)

**Implemented Thin-Layer Models ($MR$ vs. time $t$ in minutes):**
1. **Newton (Lewis):** `MR(t) = exp(-k * t)` *(1 parameter: `k`)*
2. **Page:** `MR(t) = exp(-k * t^n)` *(2 parameters: `k, n`)*
3. **Henderson–Pabis:** `MR(t) = a * exp(-k * t)` *(2 parameters: `a, k`)*
4. **Modified Page *(Optional 4th model)*:** `MR(t) = exp(-(k * t)^n)` *(2 parameters: `k, n`)*

**Data Preprocessing Rules:**
- Input observations `time_min` අනුව sort කරන්න; duplicate `time_min` තිබේ නම් clear validation error (`422`) දෙන්න.
- `moisture_ratio` තිබේ නම් කෙළින්ම භාවිත කරන්න.
- `moisture_ratio` **නැතුව** `weight_g` පමණක් තිබේ නම්:
  - $MR(t) = (W_t - W_{\text{end}}) / (W_0 - W_{\text{end}})$ *(end-weight proxy; $W_0 \le W_{\text{end}}$ නම් `422` error — `weight_g` must decrease over drying!)*
  - Output response එකේ `moistureRatioSource: "DERIVED_FROM_WEIGHT"` කියලා transparently mark කරන්න.
- Finite values (`np.isfinite`) පමණක් accept කරන්න; අවම වශයෙන් **data points 5ක්** අනිවාර්යයි.

**Curve Fitting & Metrics (`scipy.optimize.curve_fit`):**
- Bounded parameter ranges (negative `k` / blow-up වළක්වන්න):
  - `Newton`: `k in [1e-6, 1.0]`, initial `p0=[0.01]`
  - `Page` / `Modified Page`: `k in [1e-6, 1.0]`, `n in [0.1, 4.0]`, initial `p0=[0.01, 1.0]`
  - `Henderson–Pabis`: `a in [0.1, 1.5]`, `k in [1e-6, 1.0]`, initial `p0=[1.0, 0.01]`
  - `maxfev=10000`
- Metrics per converged model:
  - `R² = 1 - SS_res / SS_tot` *(if `SS_tot == 0`, return `422` — constant MR cannot be fitted!)*
  - `RMSE = sqrt(mean((y_obs - y_pred)^2))`
  - `MAE = mean(|y_obs - y_pred|)`
  - `residuals`: `[{timeMin, observedMr, predictedMr, residual}]` *(Week 4 Recharts charts වලට exact format!)*
  - `fittedCurve`: smooth curve points (e.g., 40 evenly spaced points from `0` to `t_max` for crisp plotting!)
- **Objective Best-Model Selection:**
  - Lowest `RMSE` wins (with tie-break favoring fewer parameters — e.g., Newton over Page — to discourage overfitting!).
  - Single model fails convergence → mark `converged=false` with reason, continue fitting other models.
  - **ALL** models fail convergence → raise domain error → FastAPI returns `422 UNPROCESSABLE_ENTITY`.

**Day 2 Done නම්:** `fit_all_models(...)` runs cleanly on Ginger/Beetroot/Oyster Mushroom CSVs returning finite `R²`, `RMSE`, `MAE`, residuals, and best model.

---

### Day 3 — 3-Stage Machine Drying Schedule & `LKR` Cost (`app/schedule.py`)

**Inputs:** `best_model`, `best_params`, `t_max_obs_min`, `machine_max_temp_c`, `food_max_safe_temp_c`, `rated_power_kw`, `electricity_rate_lkr_per_kwh`, optional `target_mr` (default `0.10`).

**Logic:**
1. **Safety Temperature Ceiling:**
   $$T_{\text{cap}} = \min(\text{machine\_max\_temp\_c}, \ \text{food\_max\_safe\_temp\_c})$$
   - **Invariant:** කිසිම stage එකක `tempC` අගය $T_{\text{cap}}$ ඉක්මවිය නොහැක!
2. **Estimated Total Drying Duration:**
   - Best-fit model එක numerically solve කර `MR(t) <= target_mr` වන time estimate කරන්න (observed range එකෙන් unreasonable extrapolation වළක්වන්න `[max(30 min, t_min), 1440 min]` bounds සහිතව, capped fallback noted in `assumptions`!).
3. **3-Stage Machine Schedule:**
   - **Stage 1 — Gentle Warm-up (~15% of total time):** `round(T_cap * 0.80, 1)` °C *(helps reduce case hardening risk)*
   - **Stage 2 — Main Drying (~60% of total time):** `round(T_cap * 0.95, 1)` °C *(bounded strictly `<= T_cap`)*
   - **Stage 3 — Energy-Saving Finish (~25% of total time):** `round(T_cap * 0.78, 1)` °C *(gentler finish & moisture equilibration)*
   - Stage durations sum exactly to `totalDurationMin`!
4. **Estimated Electricity Cost (`LKR`):**
   ```text
   total_hours = total_duration_min / 60.0
   est_cost_lkr = round(rated_power_kw * total_hours * electricity_rate_lkr_per_kwh, 2)
   ```
5. **Scientific Disclaimer (Always included in response!):**
   - *"Empirical thin-layer curve-fit schedule and constant-power LKR cost estimate for planning only. Final batch food safety release always requires a direct Water Activity ($a_w$) CCP check."*

**Day 3 Done නම්:** `build_schedule(...)` guarantees `stage.tempC <= T_cap`, exact duration sum, and exact `LKR` cost formula.

---

### Day 4 — FastAPI Service (`app/schemas.py`, `app/main.py`) & PyTest (`TC-05`, `TC-06`)

1. **`app/schemas.py` (Pydantic v2):**
   - `ObservationPoint`: `timeMin: float >= 0`, `moistureRatio: Optional[float]` (`0 <= mr <= 1.5`), `weightG: Optional[float]` (`>= 0`), `tempC: Optional[float]`
   - `KineticsFitRequest`: `observations` (`min_length=5`), `machineMaxTempC > 0`, `foodMaxSafeTempC > 0`, `ratedPowerKw > 0`, `electricityRateLkrPerKwh >= 0`, `targetMr` (default `0.10`, `(0, 1)`), optional `datasetLabel`
   - `KineticsFitResponse`: `bestModel`, `bestParams`, `r2`, `rmse`, `mae`, `moistureRatioSource`, `models` (all fitted models + metrics + residuals + fittedCurve), `schedule` (3 stages + `totalDurationMin` + `tempCapC` + `assumptions`), `estCostLkr`, `disclaimer`
2. **`app/main.py`:**
   - Middleware: read incoming `X-Correlation-Id` (or generate UUID) and echo it back on response header.
   - `GET /health` → `{"status": "ok", "service": "dehydratwin-ml-engine"}`
   - `POST /ml/kinetics/fit` → runs `fit_all_models` + `build_schedule`, ensures zero `NaN`/`Inf` values before JSON serialization, returns `422` on invalid data / non-convergence.
   - OpenAPI auto-docs: `http://localhost:8000/docs`
3. **`tests/test_kinetics.py` (`pytest`):**
   - `TC-05`: Valid Ginger observations → fits 3+ models, returns finite `R²`, `RMSE`, `MAE`, residuals, `bestModel`, 3-stage schedule with every `tempC <= T_cap`, and accurate `estCostLkr`.
   - `weight_g`-only input → derives `MR` accurately and sets `moistureRatioSource = "DERIVED_FROM_WEIGHT"`.
   - `TC-06`: Fewer than 5 rows, duplicate `time_min`, missing both `moistureRatio` & `weightG`, non-decreasing `weight_g`, or constant `moistureRatio` → returns `422`.
   - `T_cap` safety check: Machine `80°C` + Food `60°C` → every schedule stage strictly `<= 60°C`!

**Run check:**
```powershell
cd services/ml-engine
.\.venv\Scripts\python.exe -m pytest -v
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000
```

**Day 4 Done නම්:** `pytest` passes 100% and `http://localhost:8000/health` returns `200 OK`.

---

### Day 5 — Spring Boot Entities (`JSONB`), `RestClientConfig` & `MlEngineClient`

1. **`DryingObservation.java` (`@Table(name = "drying_observations")`):**
   - `id`, `@ManyToOne(fetch = LAZY) FoodBatch batch`, `timeMin (10,4)`, `moistureRatio (10,6)`, `weightG (12,4)`, `tempC (10,4)`.
2. **`KineticsModelRun.java` (`@Table(name = "kinetics_model_runs")`):**
   - `id`, `@ManyToOne(fetch = LAZY) FoodBatch batch`, `bestModel (len 60)`, `@JdbcTypeCode(SqlTypes.JSON) @Column(name = "params_jsonb", nullable = false, columnDefinition = "jsonb") String paramsJsonb`, `r2 (10,6)`, `rmse (10,6)`, `mae (10,6)`, `@JdbcTypeCode(SqlTypes.JSON) @Column(name = "schedule_jsonb", nullable = false, columnDefinition = "jsonb") String scheduleJsonb`, `estCostLkr (12,2)`, `createdAt`.
   - *Design Note:* Save rich metadata inside `params_jsonb` (`bestParams`, `models`, `residuals`, `fittedCurve`, `moistureRatioSource`, `datasetLabel`) and inside `schedule_jsonb` (`stages`, `tempCapC`, `totalDurationMin`, `assumptions`, `disclaimer`) so **no DB schema migration is needed** and Week 4 React charts get everything in one query!
3. **`RestClientConfig.java`:**
   - Configure `SimpleClientHttpRequestFactory` (Java standard, zero extra deps!) with `connectTimeout = 5s`, `readTimeout = 15s`.
   - Base URL bound from `@Value("${app.ml-engine.base-url:http://localhost:8000}")`.
4. **`MlEngineClient.java`:**
   - Calls `POST /ml/kinetics/fit`, sets `X-Correlation-Id: CorrelationIdFilter.currentCorrelationId()`.
   - Error mapping:
     - `HttpClientErrorException` (`400`/`422`) → `BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "KINETICS_FIT_REJECTED", ...)`
     - `HttpServerErrorException` (`5xx`) → `BusinessException(HttpStatus.BAD_GATEWAY, "ML_ENGINE_ERROR", ...)`
     - `ResourceAccessException` (connection refused / timeout) → `BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "ML_ENGINE_UNAVAILABLE", "Scientific curve-fitting service is temporarily unavailable")`
5. **`GlobalExceptionHandler.java` small update:**
   - Add handler for `MaxUploadSizeExceededException` → `413` or `400` (`FILE_TOO_LARGE`).

**Day 5 Done නම්:** Spring Boot compiles cleanly and validates `drying_observations` & `kinetics_model_runs` against PostgreSQL 16 (`ddl-auto: validate`).

---

### Day 6 — `CsvObservationParser`, `PresetDatasetLoader`, `KineticsService` & `KineticsController`

1. **`CsvObservationParser.java` (zero external CSV dependency):**
   - Strips UTF-8 BOM (`\uFEFF`) if exported from Excel.
   - Reads header case-insensitively (`time_min`, `moisture_ratio`, `weight_g`, `temp_c` / `temperature_c`).
   - Validates: header must include `time_min` AND at least one of `moisture_ratio` or `weight_g`; ignores blank lines; rejects non-numeric cells with exact row number in `400 INVALID_CSV`; caps max rows (e.g., `2000`) and max file size (`2 MB`).
   - Checks minimum `5` valid rows.
2. **`PresetDatasetLoader.java`:**
   - Safe allowlist map (`ginger`, `beetroot`, `oyster_mushroom`) — **prevents path traversal**!
   - Resolves `datasets/` directory cleanly via config property (`app.datasets.dir`, default `../../datasets` with fallback `./datasets`).
   - Returns `PresetDatasetInfo` list (`key`, `label`, `doi`, `provenance`, `filename`).
3. **`KineticsService.java` (`@Transactional`):**
   - Guards: batch must exist (`404`), and must **not** be in terminal status `PASSED` or `REJECTED` (`409 INVALID_STATE_TRANSITION`).
   - Resolves observations from either uploaded `MultipartFile` OR `preset` key (exactly one required — else `400`).
   - Calls `mlEngineClient.fitKinetics(...)` using the batch's actual `machine.maxTempC`, `machine.ratedPowerKw`, `machine.electricityRateLkrPerKwh`, and `food.maxSafeTempC`!
   - Replaces previous `drying_observations` for this batch (`deleteByBatchId` → `saveAll`) and inserts a new `kinetics_model_runs` row (preserving run history!).
   - Records `audit_events` (`KINETICS_MODEL_FIT_RUN`, batch code, `bestModel`, `R²`, `RMSE`, `estCostLkr`, dataset source).
4. **`KineticsController.java`:**
   - `GET /api/v1/kinetics/presets` (Authenticated) → list of available Mendeley presets & DOIs.
   - `POST /api/v1/batches/{id}/kinetics/fit` (`consumes = MediaType.MULTIPART_FORM_DATA_VALUE`, optional `@RequestParam("preset")`, optional `@RequestPart("file")`) → `201 Created` + `ApiResponse<KineticsRunResponse>`.
   - `GET /api/v1/batches/{id}/kinetics` (Authenticated) → latest observations + all model run records for Recharts.
5. **Update `BatchDetailResponse` & `BatchService`:**
   - Append `List<KineticsRunResponse> kineticsRuns` to `BatchDetailResponse` so Week 4 `BatchDetailPage.tsx` loads everything from one call (or dedicated `/kinetics`).

**Day 6 Done නම්:** `POST /api/v1/batches/{id}/kinetics/fit` works with both `preset=ginger` and multipart CSV file upload, persisting both DB tables + `audit_events`.

---

### Day 7 — Automated Tests, 10-Point Live Integration Smoke Matrix & Git Commit

**Java Unit Tests (`mvn test`):**
- `CsvObservationParserTest`: valid CSV, Excel BOM header, `temperature_c` alias, missing columns (`400`), non-numeric row (`400`), too few rows (`400`).
- `KineticsServiceTest`: preset run saves observations + model run + audit event; terminal `PASSED` batch blocked (`409`); `ml-engine` down maps to `503 ML_ENGINE_UNAVAILABLE`.

**Live 10-Point End-to-End Smoke Matrix (`postgres` + `ml-engine:8000` + `core-api:8080`):**

| # | Service / Scenario | Expected Result |
| :---: | :--- | :--- |
| **1** | `GET http://localhost:8000/health` | `200 OK` (`status: ok`) |
| **2** | `POST http://localhost:8000/ml/kinetics/fit` (valid sample) | `200 OK`, 3+ models, finite `R²`/`RMSE`/`MAE`, residuals, 3 stages `<= T_cap` |
| **3** | `POST http://localhost:8000/ml/kinetics/fit` (only 3 points) | `422 Unprocessable Entity` |
| **4** | `GET http://localhost:8080/api/v1/kinetics/presets` | `200 OK` (3 presets + DOIs) |
| **5** | `POST /api/v1/batches/{id}/kinetics/fit?preset=ginger` | `201 Created`, `drying_observations` & `kinetics_model_runs` populated in Postgres |
| **6** | `POST /api/v1/batches/{id}/kinetics/fit` (multipart CSV upload, `weight_g` only) | `201 Created`, `moistureRatioSource: "DERIVED_FROM_WEIGHT"` |
| **7** | `POST /api/v1/batches/{id}/kinetics/fit` (malformed CSV) | `400 INVALID_CSV` |
| **8** | `GET /api/v1/batches/{id}/kinetics` & `GET /api/v1/batches/{id}` | `200 OK` with `kineticsRuns`, residuals, `estCostLkr` |
| **9** | `POST /api/v1/batches/{passedBatchId}/kinetics/fit?preset=beetroot` | `409 INVALID_STATE_TRANSITION` |
| **10** | Stop `ml-engine`, call `POST /api/v1/batches/{id}/kinetics/fit?preset=ginger` | `503 ML_ENGINE_UNAVAILABLE` (clean JSON, core HACCP `/batches` still `200`!) |

**Also verify `docker-compose.yml` readiness:** Optionally add `ml-engine` Dockerfile (`services/ml-engine/Dockerfile`) note for Week 5 deployment (keep local Week 3 super fast with venv or Docker — pick whichever is cleanest!).

**Run commands & commit:**
```powershell
cd services/ml-engine
.\.venv\Scripts\python.exe -m pytest -v

cd ../core-api
mvn test
```
Git commit (`feat: complete week 3 fastapi kinetics engine, datasets and spring boot bridge`).

---

## 5. Common Pitfalls & Troubleshooting

| ගැටලුව | හේතුව | විසඳුම |
| :--- | :--- | :--- |
| **`NaN` / `Infinity` JSON serialization crash in FastAPI** | Unbounded `curve_fit` overflow or `SS_tot == 0`. | Parameter bounds දාන්න + `math.isfinite()` check කරලා invalid model skip / `422` raise කරන්න. |
| **Hibernate `ddl-auto: validate` fails on `JSONB`** | Missing `@JdbcTypeCode(SqlTypes.JSON)` or wrong columnDefinition. | `@JdbcTypeCode(SqlTypes.JSON)` + `@Column(columnDefinition = "jsonb")` භාවිත කරන්න. |
| **Path traversal risk on `preset` param** | User-supplied filename directly concatenated into `Path.of(...)`. | Hardcoded allowlist `Map<String, PresetDef>` එකක් විතරක් use කරන්න! |
| **Excel CSV parse fail on column 0** | UTF-8 BOM (`\uFEFF`) invisible character in `"time_min"`. | Header parse කරන්න කලින් `.replace("\uFEFF", "")` කරන්න. |
| **PowerShell `Activate.ps1` ExecutionPolicy error** | Default Windows restricted script policy. | Activate නොකර කෙළින්ම `.\.venv\Scripts\python.exe -m ...` run කරන්න! |
| **Slow / hanging Spring Boot request when FastAPI is down** | Default HTTP client infinite timeout. | `SimpleClientHttpRequestFactory` වල connect `5s` / read `15s` explicitly set කරන්න. |
| **Scientific integrity mistake** | Labeling generated demo CSVs as raw Mendeley lab data. | Real Mendeley data download කළ නොහැකි නම් `datasets/README.md` හා API `provenance` field එකේ **synthetic demo placeholder** කියලා පැහැදිලිව සඳහන් කරන්න. |

---

## 6. Week 3 Completion Checklist

- [x] `datasets/` populated with `ginger.csv`, `beetroot.csv`, `oyster_mushroom.csv` & honest `datasets/README.md` (with Mendeley DOIs)
- [x] `services/ml-engine/.venv` & `requirements.txt` installed (no heavy ML bloat)
- [x] `kinetics_models.py` fits Newton, Page, Henderson–Pabis (+ optional Modified Page) with `R²`, `RMSE`, `MAE`, residuals & `weight_g` → `MR` support
- [x] `schedule.py` generates 3-stage schedule strictly `<= T_cap` + `LKR` cost formula + scientific disclaimer
- [x] FastAPI `GET /health` & `POST /ml/kinetics/fit` working with `X-Correlation-Id` echo & OpenAPI `/docs`
- [x] `test_kinetics.py` (`pytest`) passes (`TC-05`, `TC-06`, `T_cap`, `weight_g` derivation, bad inputs)
- [x] Spring Boot `DryingObservation` & `KineticsModelRun` (`JSONB`) pass `ddl-auto: validate`
- [x] `RestClientConfig` + `MlEngineClient` enforce timeouts, propagate `X-Correlation-Id`, and map downtime to `503`
- [x] `KineticsController` (`/presets`, `/batches/{id}/kinetics/fit`, `/batches/{id}/kinetics`) + `BatchDetailResponse.kineticsRuns` working
- [x] Java unit tests (`mvn test`) + all 10 live integration smoke checks pass
- [x] Week 3 changes committed to Git

---

## 7. Week 3 එකෙන් Internship Interview එකේදී කතා කරන්න පුළුවන් කරුණු

1. *"මම **polyglot architecture** එකක් හදලා transactional HACCP logic `Java / Spring Boot` එකෙත්, numerical nonlinear curve fitting (`scipy.optimize.curve_fit`) `Python / FastAPI` එකෙත් වෙන් කළා."*
2. *"මම `X-Correlation-Id` එක `Spring Boot` → `FastAPI` REST call එක හරහා propagate කරලා, timeouts + graceful `503 SERVICE_UNAVAILABLE` fallback දැම්මා (Python service එක down වුණත් HACCP core එක වැඩ!)."*
3. *"මම `PostgreSQL JSONB` (`@JdbcTypeCode(SqlTypes.JSON)`) භාවිත කරලා full fitted curves, residuals, සහ 3-stage schedule save කළා `ddl-auto: validate` බිඳෙන්නේ නැතුව."*
4. *"මම scientific honesty පවත්වාගෙන `R²`, `RMSE`, `MAE`, residuals, dataset provenance/DOIs, සහ $T_{\text{cap}}$ safety bound පැහැදිලිව expose කළා — **curve fit ≠ food safety guarantee**."*

---

**ඊළඟ සතිය (Week 4 Preview):** React (Vite + Tailwind CSS + Recharts + Axios + `qrcode.react`) — Login, Dashboard, Profiles, Unified Batch Detail Hub (CSV upload/preset + Drying Curve & Residual Charts + 3-Stage Schedule + LKR Cost + CCP/CA/Approval + Print Certificate), Admin Audit Log page, සහ Public `/trace/:qrToken` page.
