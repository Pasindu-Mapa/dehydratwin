# Week 2 Implementation Plan
## Machine & Food Profiles, Batch Lifecycle State Machine, HACCP Auto-`HOLD`, Audit Log & Public QR (`dehydratwin`)

| කොටස | විස්තරය |
| :--- | :--- |
| **සතිය** | Week 2 of 5 (Core HACCP & Traceability Backend) |
| **ප්‍රධාන ඉලක්කය** | Machine/Food Profiles CRUD + Batch State Machine + CCP $a_w$ Auto-`HOLD` + Corrective Actions & `OWNER_ADMIN` Approval + Append-Only `audit_events` + Public QR Endpoint |
| **අදාළ SRS Requirements** | `FR-02`, `FR-03`, `FR-04`, `FR-05`, `FR-09`, `FR-10`, `FR-11`, `FR-12` (API side) · `NFR-01`, `NFR-02`, `NFR-04`, `NFR-06` |
| **ඇස්තමේන්තුගත කාලය** | දින 7ක් (දිනකට ~පැය 1.5 – 2.5) |
| **පූර්ව අවශ්‍යතාව** | [week 1.md](./week%201.md) 100%ක් Complete (`dehydratwin-postgres` healthy, JWT Auth & RBAC working) |
| **ආශ්‍රිත ලේඛන** | [project plan.md](../2.ReadMe/project%20plan.md) · [SRS_and_Business_Report.md](../docs/SRS_and_Business_Report.md) · [init.sql](../db/init.sql) |

---

## 1. Week 2 අවසානයේ අනිවාර්යයෙන් තිබිය යුතු දේ (Exit Criteria)

සතිය 2 අවසාන වන විට පහත දේවල් 100%ක් වැඩ කළ යුතුයි:
1. **Machine & Food Profiles CRUD:** `OWNER_ADMIN` ට create/update කළ හැක; `OPERATOR` ට read-only (`POST`/`PUT` → `403 Forbidden`).
2. **Batch Lifecycle State Machine:** `PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD` / `REJECTED` transitions backend එකෙන් strictly enforce වීම (illegal jump → `400`/`409`).
3. **CCP $a_w$ Check & Auto-`HOLD`:** `measured_aw > limit_aw` නම් **එකම `@Transactional` transaction එකක් ඇතුළේ** `batch_ccp_logs` save වී batch එක ස්වයංක්‍රීයව `HOLD` වීම (`measured_aw <= limit_aw` නම් `PASSED`).
4. **Corrective Action & Admin Approval Gate:** `HOLD` batch එකකට corrective action + `retest_aw` submit කළ පසු, **`OWNER_ADMIN` පමණක්** `HOLD` → `PASSED` / `REJECTED` කළ හැක (`OPERATOR` → `403 Forbidden`).
5. **Immutable `audit_events`:** සෑම වැදගත් ක්‍රියාවක්ම `correlation_id` සමඟ append-only වගුවේ සටහන් වීම (DB trigger `trg_audit_events_immutable` + API layer no `PUT`/`DELETE`); `GET /api/v1/audit-events` එක `OWNER_ADMIN` ට පමණයි.
6. **Public QR Traceability API:** `GET /api/v1/public/trace/{qrToken}` unauthenticated access (`200 OK`), **emails / hashes / internal electricity cost leak නොවී** safe summary එකක් පමණක් return කිරීම.
7. **Automated Tests + `ddl-auto: validate`:** `TC-01` – `TC-04` ඇතුළු unit + MockMvc RBAC tests pass වීම සහ live smoke checks 12ම pass වීම.

> **Week 2 Scope Rule:** මේ සතියේ `FastAPI` / `SciPy` (`ml-engine`) හෝ `React` UI හදන්න එපා. Spring Boot core HACCP domain එක 100% solid කරලා තිබුණොත් Week 3 (Python) සහ Week 4 (React) ඉතාම ලේසි වෙනවා.

---

## 2. Week 2 එකේදී අලුතින් එකතු වෙන Folder Structure එක

*(Week 1 files — `common/`, `config/`, `auth/` — දැනටමත් හදලා තියෙනවා.)*

```text
services/core-api/src/
├── main/java/com/dehydratwin/
│   ├── config/
│   │   └── SecurityConfig.java              # Update: URL-level RBAC matchers for Week 2
│   ├── auth/
│   │   └── AuthService.java                 # Optional small update: audit log on user register
│   ├── profile/
│   │   ├── MachineProfile.java
│   │   ├── FoodProfile.java
│   │   ├── MachineProfileRepository.java
│   │   ├── FoodProfileRepository.java
│   │   ├── ProfileService.java
│   │   ├── ProfileController.java
│   │   └── dto/
│   │       ├── MachineProfileRequest.java
│   │       ├── MachineProfileResponse.java
│   │       ├── FoodProfileRequest.java
│   │       └── FoodProfileResponse.java
│   ├── batch/
│   │   ├── BatchStatus.java                 # PLANNED..REJECTED + allowed transition rules
│   │   ├── FoodBatch.java
│   │   ├── FoodBatchRepository.java
│   │   ├── BatchService.java
│   │   ├── BatchController.java
│   │   ├── PublicTraceController.java       # GET /api/v1/public/trace/{qrToken}
│   │   └── dto/
│   │       ├── CreateBatchRequest.java
│   │       ├── UpdateBatchStatusRequest.java
│   │       ├── BatchSummaryResponse.java
│   │       ├── BatchDetailResponse.java
│   │       └── PublicTraceResponse.java
│   └── haccp/
│       ├── CorrectiveActionStatus.java      # SUBMITTED, APPROVED, REJECTED
│       ├── BatchCcpLog.java
│       ├── CorrectiveAction.java
│       ├── AuditEvent.java
│       ├── BatchCcpLogRepository.java
│       ├── CorrectiveActionRepository.java
│       ├── AuditEventRepository.java
│       ├── AuditEventService.java
│       ├── HaccpService.java
│       ├── HaccpController.java             # ccp-check, corrective-actions, approve
│       ├── AuditEventController.java        # GET /api/v1/audit-events (OWNER_ADMIN)
│       └── dto/
│           ├── CcpCheckRequest.java
│           ├── CcpLogResponse.java
│           ├── CorrectiveActionRequest.java
│           ├── CorrectiveActionResponse.java
│           ├── BatchApprovalRequest.java
│           └── AuditEventResponse.java
└── test/java/com/dehydratwin/
    ├── batch/
    │   └── BatchStateMachineTest.java       # TC-01 & transition rules
    ├── haccp/
    │   └── HaccpServiceTest.java            # TC-02, CA guard, approval retest_aw check
    └── security/
        └── Week2SecurityMvcTest.java        # TC-03 (403 RBAC) & TC-04 (public QR privacy)
```

---

## 3. DB Schema Alignment Rules (`db/init.sql` ↔ JPA Entities)

`application.yml` එකේ `ddl-auto: validate` තියෙන නිසා SQL column precision/scale exact match කරන්න:

| PostgreSQL Type (`init.sql`) | Java Field Type & Annotation |
| :--- | :--- |
| `BIGSERIAL` | `Long` + `@GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `NUMERIC(10, 4)` | `BigDecimal` + `@Column(precision = 10, scale = 4)` |
| `NUMERIC(12, 2)` | `BigDecimal` + `@Column(precision = 12, scale = 2)` |
| `NUMERIC(6, 4)` | `BigDecimal` + `@Column(precision = 6, scale = 4)` |
| `TIMESTAMPTZ` | `OffsetDateTime` |
| `TEXT` | `String` + `@Column(columnDefinition = "text")` |
| `BOOLEAN` | `Boolean` (හෝ `boolean`) |

> **වැදගත් (`BigDecimal` Rule):** Water activity compare කරන්න කවදාවත් `equals()` හෝ `==` පාවිච්චි කරන්න එපා (`0.60` ≠ `0.6000` with `equals()`). **හැමවිටම `compareTo()`** භාවිත කරන්න: `measuredAw.compareTo(limitAw) <= 0`.

---

## 4. Day-by-Day Implementation Plan (Days 1–7)

### Day 1 — Immutable `audit_events` Module (`haccp/`) & `SecurityConfig` Update

**මුලින්ම Audit module එක හදන්න** — එතකොට Days 2–5 වල හදන හැම write action එකකින්ම කෙළින්ම `auditEventService.record(...)` call කරන්න පුළුවන්!

1. **`AuditEvent.java` (`@Table(name = "audit_events")`):**
   - `id`, `correlationId` (`correlation_id`, len 64), `actorEmail` (`actor_email`), `actorRole` (`actor_role`), `eventType` (`event_type`, len 80), `batchId` (`batch_id`, **nullable** `Long`), `summary` (`TEXT`), `createdAt` (`OffsetDateTime`).
   - *Design Choice:* `batchId` එක plain `Long` එකක් විදිහට map කළාම `batch` service ↔ `haccp` service circular dependency නැතුව සරලව save/query කරන්න පුළුවන්.
2. **`AuditEventRepository extends JpaRepository<AuditEvent, Long>`:**
   - `List<AuditEvent> findAllByOrderByCreatedAtDesc();`
   - `List<AuditEvent> findByBatchIdOrderByCreatedAtDesc(Long batchId);`
   - `List<AuditEvent> findByEventTypeOrderByCreatedAtDesc(String eventType);`
   - `List<AuditEvent> findByBatchIdAndEventTypeOrderByCreatedAtDesc(Long batchId, String eventType);`
3. **`AuditEventService.java`:**
   - Method: `record(String actorEmail, String actorRole, String eventType, Long batchId, String summary)`
   - Automatically pulls `CorrelationIdFilter.currentCorrelationId()` and saves a new `AuditEvent`.
   - Method: `findEvents(Long batchId, String eventType)` returning `List<AuditEventResponse>`.
   - **No update / delete methods!** (DB level එකෙත් `trg_audit_events_immutable` trigger එක already active.)
4. **`AuditEventController.java`:**
   - `GET /api/v1/audit-events?batchId=&eventType=` (`@PreAuthorize("hasRole('OWNER_ADMIN')")`) → `200 OK` + `ApiResponse<List<AuditEventResponse>>`.
5. **`SecurityConfig.java` Double-Defense Rules (URL-level RBAC):**
   ```java
   .requestMatchers(HttpMethod.POST, "/api/v1/machines/**", "/api/v1/foods/**").hasRole("OWNER_ADMIN")
   .requestMatchers(HttpMethod.PUT, "/api/v1/machines/**", "/api/v1/foods/**").hasRole("OWNER_ADMIN")
   .requestMatchers(HttpMethod.POST, "/api/v1/batches/*/approve").hasRole("OWNER_ADMIN")
   .requestMatchers(HttpMethod.GET, "/api/v1/audit-events/**").hasRole("OWNER_ADMIN")
   ```
   *(Optional small touch in `AuthService.register`: log `USER_REGISTERED` event to `audit_events` using the acting admin's email from `Authentication`!)*

**Day 1 Done නම්:** `AuditEvent` validates cleanly against `db/init.sql`, `GET /api/v1/audit-events` returns `403` for `OPERATOR` and `200` for `OWNER_ADMIN`.

---

### Day 2 — Machine & Food Profiles CRUD (`profile/` · `FR-02`, `FR-03`)

1. **`MachineProfile.java` (`machine_profiles`):**
   - `id`, `name` (unique), `dryerType` (`dryer_type`), `trayCount` (`tray_count`), `maxTempC` (`max_temp_c`, `10,4`), `ratedPowerKw` (`rated_power_kw`, `10,4`), `electricityRateLkrPerKwh` (`electricity_rate_lkr_per_kwh`, `12,2`).
2. **`FoodProfile.java` (`food_profiles`):**
   - `id`, `name` (unique), `category`, `targetAwMax` (`target_aw_max`, `6,4`), `maxSafeTempC` (`max_safe_temp_c`, `10,4`).
3. **DTOs & Jakarta Validation:**
   - `MachineProfileRequest`: `@NotBlank name`, `@NotBlank dryerType`, `@NotNull @Min(1) trayCount`, `@NotNull @DecimalMin(value="0.0", inclusive=false) maxTempC`, `@NotNull @DecimalMin(value="0.0", inclusive=false) ratedPowerKw`, `@NotNull @DecimalMin(value="0.0", inclusive=true) electricityRateLkrPerKwh`.
   - `FoodProfileRequest`: `@NotBlank name`, `@NotBlank category`, `@NotNull @DecimalMin(value="0.0", inclusive=false) @DecimalMax(value="1.0", inclusive=false) targetAwMax`, `@NotNull @DecimalMin(value="0.0", inclusive=false) maxSafeTempC`.
4. **`ProfileService.java`:**
   - Duplicate name check on create/update → `BusinessException(HttpStatus.CONFLICT, "MACHINE_NAME_EXISTS" / "FOOD_NAME_EXISTS", ...)`.
   - Missing ID on `GET`/`PUT` → `404 Not Found` (`MACHINE_NOT_FOUND` / `FOOD_NOT_FOUND`).
   - Record audit events: `MACHINE_PROFILE_CREATED`, `MACHINE_PROFILE_UPDATED`, `FOOD_PROFILE_CREATED`, `FOOD_PROFILE_UPDATED`.
5. **`ProfileController.java`:**
   - `GET /api/v1/machines` & `GET /api/v1/machines/{id}` (Authenticated)
   - `POST /api/v1/machines` & `PUT /api/v1/machines/{id}` (`@PreAuthorize("hasRole('OWNER_ADMIN')")`)
   - `GET /api/v1/foods` & `GET /api/v1/foods/{id}` (Authenticated)
   - `POST /api/v1/foods` & `PUT /api/v1/foods/{id}` (`@PreAuthorize("hasRole('OWNER_ADMIN')")`)

**Day 2 Done නම්:** Seeded machines (2) & foods (3) return on `GET`, `OWNER_ADMIN` creates/updates profiles with audit trail, `OPERATOR` receives `403` on writes.

---

### Day 3 — Food Batch & Lifecycle State Machine (`batch/` · `FR-04`, `FR-05`)

1. **`BatchStatus.java` (Enum + Single Source of Truth Transition Rules):**
   ```java
   PLANNED, DRYING, QA_CHECK, PASSED, HOLD, REJECTED
   ```
   | Current Status | Allowed Manual Status API (`PATCH /status`) | Allowed System / HACCP Transitions |
   | :--- | :--- | :--- |
   | `PLANNED` | `DRYING` | — |
   | `DRYING` | `QA_CHECK` | — |
   | `QA_CHECK` | ❌ (Only via `/ccp-check`!) | `PASSED` (compliant) or `HOLD` (auto-breach) |
   | `HOLD` | ❌ (Only via `/approve`!) | `PASSED` / `REJECTED` (`OWNER_ADMIN` only) |
   | `PASSED` | ❌ (Terminal state) | — |
   | `REJECTED` | ❌ (Terminal state) | — |

   > **Important Design Note:** `PATCH /api/v1/batches/{id}/status` එකෙන් `PLANNED → DRYING` සහ `DRYING → QA_CHECK` පමණක් allow කරන්න. කාටවත් manual status update එකකින් `PASSED` වලට bypass කරන්න බැරි වෙන්න ඕන (`409 Conflict` / `INVALID_STATE_TRANSITION`)!

2. **`FoodBatch.java` (`food_batches`):**
   - `id`, `batchCode` (unique), `@ManyToOne(fetch = LAZY) FoodProfile foodProfile`, `@ManyToOne(fetch = LAZY) MachineProfile machine`, `@Enumerated(EnumType.STRING) BatchStatus status`, `BigDecimal batchWeightKg` (`10,4`), `String qrToken` (unique), `@ManyToOne(fetch = LAZY) User createdBy`, `OffsetDateTime createdAt`.
3. **Code & Token Generation (`BatchService`):**
   - `batchCode`: උදා `BTH-20261229-A3F9` (`DateTimeFormatter` + short uppercase hex/UUID segment).
   - `qrToken`: Unguessable URL-safe token (`UUID.randomUUID().toString().replace("-", "")` or `SecureRandom` hex).
   - New batch always starts in `BatchStatus.PLANNED`.
   - Record audit events: `BATCH_CREATED`, `BATCH_STATUS_CHANGED`.
4. **`BatchController.java`:**
   - `GET /api/v1/batches?status=` (Optional status filter; returns `List<BatchSummaryResponse>`)
   - `POST /api/v1/batches` (`CreateBatchRequest`: `foodProfileId`, `machineId`, `@DecimalMin(>0) batchWeightKg`) → `201 Created`
   - `GET /api/v1/batches/{id}` → `200 OK` + `BatchDetailResponse` *(batch info + `foodProfile` + `machine` + `ccpLogs` + `correctiveActions` + `auditEvents` — Week 3 එකේ `kineticsRuns` add කරන්න clean structure!)*
   - `PATCH /api/v1/batches/{id}/status` (`UpdateBatchStatusRequest`: `{ status: "DRYING" | "QA_CHECK" }`) → `200 OK`

**Day 3 Done නම්:** `PLANNED → PASSED` illegal jump returns `409 INVALID_STATE_TRANSITION`, while `PLANNED → DRYING → QA_CHECK` succeeds with audit entries.

---

### Day 4 — CCP $a_w$ Check & Automatic `HOLD` (`haccp/` · `FR-09`)

1. **`BatchCcpLog.java` (`batch_ccp_logs`):**
   - `id`, `@ManyToOne(fetch = LAZY) FoodBatch batch`, `BigDecimal measuredAw` (`6,4`), `BigDecimal measuredTempC` (`10,4`, nullable), `BigDecimal limitAw` (`6,4`), `boolean isCompliant`, `@ManyToOne(fetch = LAZY) User recordedBy`, `OffsetDateTime createdAt`.
2. **`CcpCheckRequest`:**
   - `@NotNull @DecimalMin(value="0.0", inclusive=false) @DecimalMax(value="1.0", inclusive=false) BigDecimal measuredAw`
   - `BigDecimal measuredTempC` (optional)
3. **`HaccpService.recordCcpCheck(batchId, request, actorEmail)` (`@Transactional`):**
   - Load batch; verify `batch.getStatus() == BatchStatus.QA_CHECK` (else throw `409 INVALID_STATE_TRANSITION` — e.g. cannot run CCP check on `PLANNED`, `PASSED`, or `REJECTED` batch).
   - Snapshot active limit: `BigDecimal limitAw = batch.getFoodProfile().getTargetAwMax();` *(food profile පස්සේ වෙනස් කළත් historical CCP log එකේ limit එක වෙනස් නොවෙන්න!)*.
   - Compute: `boolean compliant = request.measuredAw().compareTo(limitAw) <= 0;`
   - Save `BatchCcpLog`.
   - **Atomic Auto-Transition:**
     - If `compliant` → `batch.setStatus(BatchStatus.PASSED)` + audit event `CCP_CHECK_PASSED`.
     - If `!compliant` → `batch.setStatus(BatchStatus.HOLD)` + audit event `CCP_BREACH_HOLD` *(summary: `measured_aw=0.7200 exceeded limit_aw=0.6000; auto-transitioned to HOLD`)*.
4. **`HaccpController.java`:**
   - `POST /api/v1/batches/{id}/ccp-check` (Authenticated) → `201 Created` + `ApiResponse<CcpLogResponse>` (include `resultingBatchStatus` so UI immediately knows whether it went `PASSED` or `HOLD`!).

**Day 4 Done නම්:** `measured_aw = 0.72` vs `0.60` atomically sets batch to `HOLD` and writes `CCP_BREACH_HOLD`; `measured_aw = 0.55` sets batch to `PASSED`.

---

### Day 5 — Corrective Actions & `OWNER_ADMIN` Approval Gate (`haccp/` · `FR-10`)

1. **`CorrectiveActionStatus.java`:** `SUBMITTED`, `APPROVED`, `REJECTED`
2. **`CorrectiveAction.java` (`corrective_actions`):**
   - `id`, `@ManyToOne(fetch = LAZY) FoodBatch batch`, `@ManyToOne(fetch = LAZY) BatchCcpLog ccpLog`, `String actionTaken` (`TEXT`), `BigDecimal retestAw` (`6,4`, nullable), `@ManyToOne(fetch = LAZY) User submittedBy`, `@ManyToOne(fetch = LAZY) User approvedBy` (nullable), `@Enumerated(EnumType.STRING) CorrectiveActionStatus status`, `OffsetDateTime createdAt`.
3. **Submit Corrective Action (`POST /api/v1/batches/{id}/corrective-actions`):**
   - Request (`CorrectiveActionRequest`): `Long ccpLogId` (optional — if null, pick latest non-compliant CCP log for this batch), `@NotBlank String actionTaken`, `@DecimalMin(value="0.0", inclusive=false) @DecimalMax(value="1.0", inclusive=false) BigDecimal retestAw` (optional at draft or required before approval).
   - Guard: Batch MUST be in `HOLD` status (else `409 INVALID_STATE_TRANSITION`).
   - Guard: If `ccpLogId` provided, verify it belongs to `batchId` and is non-compliant (`!ccpLog.isCompliant()`, else `400`/`409`).
   - Save with `status = SUBMITTED`, `approvedBy = null`.
   - Write audit event `CORRECTIVE_ACTION_SUBMITTED`.
4. **Admin Approve / Reject (`POST /api/v1/batches/{id}/approve` — `@PreAuthorize("hasRole('OWNER_ADMIN')")`):**
   - Request (`BatchApprovalRequest`): `@NotNull BatchStatus decision` (only `PASSED` or `REJECTED` allowed!), `Long correctiveActionId` (optional — if null, pick latest `SUBMITTED` CA for this batch).
   - Guard: `decision` must be `PASSED` or `REJECTED` (else `400 INVALID_DECISION`).
   - Guard: Batch MUST be in `HOLD` status (else `409 INVALID_STATE_TRANSITION`).
   - Guard: A `SUBMITTED` corrective action MUST exist for this batch (else `409 CORRECTIVE_ACTION_REQUIRED`).
   - **Food-Safety Re-test Guard (Super clean HACCP rule!):** If `decision == PASSED`, verify `ca.getRetestAw() != null` AND `ca.getRetestAw().compareTo(ca.getCcpLog().getLimitAw()) <= 0` (else `409 RETEST_AW_NOT_COMPLIANT`).
   - Atomically (`@Transactional`) update:
     - `ca.setApprovedBy(adminUser)`
     - `ca.setStatus(decision == PASSED ? APPROVED : REJECTED)`
     - `batch.setStatus(decision)`
     - Write audit event `BATCH_APPROVED` or `BATCH_REJECTED` (including admin email, batch code, re-test $a_w$).

**Day 5 Done නම්:** `OPERATOR` cannot approve (`403`), `OWNER_ADMIN` cannot pass a `HOLD` batch without a compliant corrective action + `retest_aw`, and valid approval updates CA + batch + audit log atomically.

---

### Day 6 — Public QR Traceability Endpoint (`batch/` · `FR-12`)

1. **`PublicTraceResponse.java` (Privacy-Safe DTO — Strict Allowlist!):**
   - ✅ **Include:**
     - `String batchCode`
     - `String foodName`
     - `String foodCategory`
     - `String machineName`
     - `String dryerType`
     - `BatchStatus status`
     - `BigDecimal batchWeightKg`
     - `BigDecimal targetAwMax`
     - `BigDecimal latestMeasuredAw` *(latest CCP reading, or `retestAw` if approved — clearly labeled!)*
     - `Boolean isCompliant`
     - `boolean correctiveActionCompleted`
     - `OffsetDateTime createdAt`
     - `OffsetDateTime lastCheckedAt`
     - `String disclaimer` *(e.g., `"Public traceability summary. Final release requires verified Water Activity (aw) CCP compliance."`)*
   - ❌ **NEVER Include:** `email`, `fullName`, `passwordHash`, `createdBy` / `recordedBy` / `approvedBy` IDs, `electricityRateLkrPerKwh`, `estCostLkr`, or internal audit summaries.
2. **`PublicTraceController.java`:**
   - `GET /api/v1/public/trace/{qrToken}` (already `.permitAll()` in `SecurityConfig.java`!)
   - Invalid/unknown `qrToken` → `404 Not Found` (`BATCH_NOT_FOUND`).

**Day 6 Done නම්:** Unauthenticated `GET /api/v1/public/trace/{qrToken}` returns `200 OK` with safe JSON only; random token returns `404`.

---

### Day 7 — Automated Tests, Live Smoke Matrix & Git Commit

**Automated Tests to Write:**
1. **`BatchStateMachineTest.java` (JUnit 5):**
   - `TC-01`: `PLANNED → PASSED` throws `BusinessException` (`409`).
   - `PLANNED → DRYING → QA_CHECK` succeeds.
   - Terminal states (`PASSED`, `REJECTED`) cannot transition anywhere.
2. **`HaccpServiceTest.java` (JUnit 5 + Mockito):**
   - `TC-02`: CCP check `measured_aw = 0.72` vs `limit_aw = 0.60` transitions batch to `HOLD` and writes `CCP_BREACH_HOLD`.
   - Compliant CCP check `measured_aw = 0.55` vs `0.60` transitions batch to `PASSED`.
   - Approve `HOLD → PASSED` fails if no corrective action exists or `retest_aw > limit_aw`.
   - Approve `HOLD → PASSED` with compliant `retest_aw = 0.57` updates CA (`APPROVED`), batch (`PASSED`), and writes `BATCH_APPROVED`.
3. **`Week2SecurityMvcTest.java` (`@WebMvcTest` + `SecurityConfig`):**
   - `TC-03`: `OPERATOR` calling `POST /api/v1/batches/1/approve`, `POST /api/v1/machines`, `POST /api/v1/foods`, `GET /api/v1/audit-events` → all return `403 Forbidden` JSON.
   - `TC-04`: Unauthenticated `GET /api/v1/public/trace/sample-token` → returns `200 OK` and JSON does **not** contain `email`, `passwordHash`, or `electricityRateLkrPerKwh`.

**Live 12-Point Smoke Test Matrix (against `dehydratwin-postgres`):**

| # | Scenario | Role / Token | Expected Result |
| :---: | :--- | :--- | :--- |
| **1** | `GET /api/v1/machines` & `/foods` | `OPERATOR` | `200 OK` (2 seeded machines, 3 foods) |
| **2** | `POST /api/v1/machines` | `OPERATOR` | `403 Forbidden` |
| **3** | `POST /api/v1/foods` (invalid `targetAwMax = 1.2`) | `OWNER_ADMIN` | `400 VALIDATION_ERROR` |
| **4** | `POST /api/v1/batches` (Ginger + Dryer A) | `OPERATOR` | `201 Created` (`status: PLANNED`, unique `qrToken`) |
| **5** | `PATCH /api/v1/batches/{id}/status` (`PASSED`) | `OPERATOR` | `409 INVALID_STATE_TRANSITION` |
| **6** | `PATCH /api/v1/batches/{id}/status` (`DRYING` → `QA_CHECK`) | `OPERATOR` | `200 OK` |
| **7** | `POST /api/v1/batches/{id}/ccp-check` (`measuredAw = 0.72`) | `OPERATOR` | `201 Created` (`isCompliant: false`, batch auto-`HOLD`) |
| **8** | `POST /api/v1/batches/{id}/approve` (`PASSED`) | `OPERATOR` | `403 Forbidden` |
| **9** | `POST /api/v1/batches/{id}/corrective-actions` (`retestAw = 0.56`) | `OPERATOR` | `201 Created` (`status: SUBMITTED`) |
| **10** | `POST /api/v1/batches/{id}/approve` (`PASSED`) | `OWNER_ADMIN` | `200 OK` (batch `PASSED`, CA `APPROVED`) |
| **11** | `GET /api/v1/audit-events?batchId={id}` | `OWNER_ADMIN` | `200 OK` (full chronological trail with `correlationId`) |
| **12** | `GET /api/v1/public/trace/{qrToken}` | None | `200 OK` (safe subset only; no email/hash/cost) |

**Bonus DB Immutability Check (PowerShell):**
```powershell
docker exec dehydratwin-postgres psql -U dehydra_user -d dehydratwin -c "UPDATE audit_events SET summary = 'tampered' WHERE id = 1;"
# Expected: ERROR: audit_events table is append-only and cannot be modified or deleted
```

**Run tests & commit:**
```powershell
cd services/core-api
mvn test
```
Git commit (`feat: complete week 2 profiles, batch lifecycle, haccp auto-hold, audit log and public qr api`).

---

## 5. Common Pitfalls & Troubleshooting

| ගැටලුව | හේතුව | විසඳුම |
| :--- | :--- | :--- |
| **`BigDecimal` compare bug (`0.60` vs `0.6000`)** | `BigDecimal.equals()` scale එකත් check කරනවා. | හැමවිටම `a.compareTo(b) <= 0` භාවිත කරන්න. |
| **`SchemaManagementException` (ddl-auto: validate)** | `NUMERIC(6,4)` / `NUMERIC(10,4)` / `NUMERIC(12,2)` scale mismatch. | `@Column(precision = ..., scale = ...)` [init.sql](../db/init.sql) එකට exact match කරන්න. |
| **`LazyInitializationException` in JSON response** | `open-in-view: false` නිසා Controller එකේ LAZY entity serialize වීම. | Entity එක කෙළින්ම return නොකර **`@Transactional(readOnly = true)` service layer එක ඇතුළෙම DTO record එකට map** කරන්න. |
| **Circular Bean / Dependency (`batch` ↔ `haccp`)** | `BatchService` හා `HaccpService` දෙකම එකිනෙකා inject කරගැනීම. | `AuditEventService` separate තියාගන්න; `BatchDetailResponse` assemble කරන read call එක repository injection හරහා clean තියාගන්න. |
| **Public QR leaking internal fields** | `BatchDetailResponse` එක public endpoint එකෙත් reuse කිරීම. | Dedicated `PublicTraceResponse` allowlist DTO එකක් පමණක් භාවිත කරන්න. |
| **PowerShell `curl` JSON escaping error** | Windows PowerShell 5.1 inline double-quote stripping. | JSON string එක pipe කරන්න (`'{"a":1}' \| curl.exe -d "@-" ...`) හෝ Swagger UI / Postman භාවිත කරන්න. |

---

## 6. Week 2 Completion Checklist

- [x] `audit_events` entity, repository, append-only `AuditEventService`, and `OWNER_ADMIN`-only `GET /api/v1/audit-events` working
- [x] DB trigger `trg_audit_events_immutable` confirmed rejecting `UPDATE`/`DELETE`
- [x] `SecurityConfig` updated with URL-level RBAC rules for Week 2 endpoints
- [x] Machine & Food Profiles CRUD working (`OWNER_ADMIN` write, `OPERATOR` read-only, `409` on duplicates, audit logged)
- [x] `food_batches` lifecycle state machine enforced (`PLANNED` → `DRYING` → `QA_CHECK` → `PASSED` / `HOLD` / `REJECTED`)
- [x] `POST /api/v1/batches/{id}/ccp-check` atomically triggers auto-`HOLD` on `measured_aw > limit_aw`
- [x] Corrective Action submit + `OWNER_ADMIN`-only `/approve` with `retest_aw` safety guard working
- [x] Privacy-safe `GET /api/v1/public/trace/{qrToken}` working (`200` valid, `404` invalid, zero secret/email/cost leaks)
- [x] `BatchStateMachineTest`, `HaccpServiceTest`, and `Week2SecurityMvcTest` pass alongside Week 1 tests (`mvn test`)
- [x] All 12 live smoke checks pass against Docker PostgreSQL 16
- [x] Week 2 changes committed to Git

---

## 7. Week 2 එකෙන් Internship Interview එකේදී කතා කරන්න පුළුවන් කරුණු

1. *"මම HACCP business rule එකක් **atomically (`@Transactional`)** enforce කළා: $a_w$ limit එක ඉක්මවුවොත් batch එක auto-`HOLD` වෙනවා; `OPERATOR` කෙනෙකුට `HOLD → PASSED` කරන්න `403 Forbidden` වෙනවා; `OWNER_ADMIN` ට පවා compliant `retest_aw` සහිත corrective action එකක් නැතුව release කරන්න බැහැ."*
2. *"මම **`audit_events` immutability** layers දෙකකින් protect කළා — API layer එකේ `PUT`/`DELETE` endpoints නැහැ, PostgreSQL layer එකේ `BEFORE UPDATE OR DELETE` trigger එකකින් direct SQL tampering පවා block කළා."*
3. *"මම historical CCP integrity රකින්න check කරන වෙලාවේ food profile එකේ `target_aw_max` එක **`limit_aw` snapshot එකක්** විදිහට `batch_ccp_logs` එකේ save කළා."*
4. *"මම `open-in-view: false` එක්ක DTO allowlist pattern එක භාවිත කරලා Public QR endpoint එකෙන් emails/cost/internal IDs leak වෙන එක වැළැක්වුවා."*

---

**ඊළඟ සතිය (Week 3 Preview):** Python 3.11 + FastAPI + SciPy (`services/ml-engine`), public Mendeley datasets (*Ginger* / *Beetroot* / *Oyster Mushroom*), thin-layer curve fitting (`Newton`, `Page`, `Henderson–Pabis`), `R²`/`RMSE`/`MAE` + residuals, 3-stage drying schedule + `LKR` cost estimation, සහ Spring Boot ↔ FastAPI REST bridge (`POST /api/v1/batches/{id}/kinetics/fit`).
