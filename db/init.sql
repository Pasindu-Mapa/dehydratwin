-- ============================================================================
-- Smart Machine Dehydration Optimizer & HACCP Traceability Platform (dehydratwin)
-- PostgreSQL 16 Initialization Script (9 Core MVP Tables + Seed Data)
-- ============================================================================

BEGIN;

-- 1. Users (RBAC: OPERATOR | OWNER_ADMIN)
CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(150) NOT NULL,
    role            VARCHAR(30)  NOT NULL CHECK (role IN ('OPERATOR', 'OWNER_ADMIN')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. Machine Profiles (Mechanical Dehydrators Only)
CREATE TABLE machine_profiles (
    id                              BIGSERIAL PRIMARY KEY,
    name                            VARCHAR(150)   NOT NULL UNIQUE,
    dryer_type                      VARCHAR(80)    NOT NULL,
    tray_count                      INTEGER        NOT NULL CHECK (tray_count > 0),
    max_temp_c                      NUMERIC(10, 4) NOT NULL CHECK (max_temp_c > 0),
    rated_power_kw                  NUMERIC(10, 4) NOT NULL CHECK (rated_power_kw > 0),
    electricity_rate_lkr_per_kwh    NUMERIC(12, 2) NOT NULL CHECK (electricity_rate_lkr_per_kwh >= 0)
);

-- 3. Food Profiles (Safety Thresholds: target_aw_max & max_safe_temp_c)
CREATE TABLE food_profiles (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(150)   NOT NULL UNIQUE,
    category            VARCHAR(80)    NOT NULL,
    target_aw_max       NUMERIC(6, 4)  NOT NULL CHECK (target_aw_max > 0 AND target_aw_max < 1),
    max_safe_temp_c     NUMERIC(10, 4) NOT NULL CHECK (max_safe_temp_c > 0)
);

-- 4. Food Batches (Lifecycle State Machine + Public QR Token)
CREATE TABLE food_batches (
    id                  BIGSERIAL PRIMARY KEY,
    batch_code          VARCHAR(60)    NOT NULL UNIQUE,
    food_profile_id     BIGINT         NOT NULL REFERENCES food_profiles(id),
    machine_id          BIGINT         NOT NULL REFERENCES machine_profiles(id),
    status              VARCHAR(30)    NOT NULL CHECK (status IN ('PLANNED', 'DRYING', 'QA_CHECK', 'PASSED', 'HOLD', 'REJECTED')),
    batch_weight_kg     NUMERIC(10, 4) NOT NULL CHECK (batch_weight_kg > 0),
    qr_token            VARCHAR(100)   NOT NULL UNIQUE,
    created_by          BIGINT         NOT NULL REFERENCES users(id),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- 5. Drying Observations (Uploaded CSV or Preset Time-Series Data)
CREATE TABLE drying_observations (
    id                  BIGSERIAL PRIMARY KEY,
    batch_id            BIGINT         NOT NULL REFERENCES food_batches(id) ON DELETE CASCADE,
    time_min            NUMERIC(10, 4) NOT NULL CHECK (time_min >= 0),
    moisture_ratio      NUMERIC(10, 6) CHECK (moisture_ratio IS NULL OR (moisture_ratio >= 0 AND moisture_ratio <= 1.5)),
    weight_g            NUMERIC(12, 4) CHECK (weight_g IS NULL OR weight_g >= 0),
    temp_c              NUMERIC(10, 4)
);

-- 6. Kinetics Model Runs (SciPy Curve-Fit Metrics + 3-Stage Schedule + LKR Cost)
CREATE TABLE kinetics_model_runs (
    id                  BIGSERIAL PRIMARY KEY,
    batch_id            BIGINT         NOT NULL REFERENCES food_batches(id) ON DELETE CASCADE,
    best_model          VARCHAR(60)    NOT NULL,
    params_jsonb        JSONB          NOT NULL,
    r2                  NUMERIC(10, 6) NOT NULL,
    rmse                NUMERIC(10, 6) NOT NULL,
    mae                 NUMERIC(10, 6) NOT NULL,
    schedule_jsonb      JSONB          NOT NULL,
    est_cost_lkr        NUMERIC(12, 2) NOT NULL CHECK (est_cost_lkr >= 0),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- 7. Batch CCP Logs (Water Activity Check — Triggers Auto-HOLD on Breach)
CREATE TABLE batch_ccp_logs (
    id                  BIGSERIAL PRIMARY KEY,
    batch_id            BIGINT         NOT NULL REFERENCES food_batches(id) ON DELETE CASCADE,
    measured_aw         NUMERIC(6, 4)  NOT NULL CHECK (measured_aw > 0 AND measured_aw < 1),
    measured_temp_c     NUMERIC(10, 4),
    limit_aw            NUMERIC(6, 4)  NOT NULL CHECK (limit_aw > 0 AND limit_aw < 1),
    is_compliant        BOOLEAN        NOT NULL,
    recorded_by         BIGINT         NOT NULL REFERENCES users(id),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- 8. Corrective Actions (Submitted by OPERATOR, Approved/Rejected by OWNER_ADMIN)
CREATE TABLE corrective_actions (
    id                  BIGSERIAL PRIMARY KEY,
    batch_id            BIGINT        NOT NULL REFERENCES food_batches(id) ON DELETE CASCADE,
    ccp_log_id          BIGINT        NOT NULL REFERENCES batch_ccp_logs(id) ON DELETE CASCADE,
    action_taken        TEXT          NOT NULL,
    retest_aw           NUMERIC(6, 4) CHECK (retest_aw IS NULL OR (retest_aw > 0 AND retest_aw < 1)),
    submitted_by        BIGINT        NOT NULL REFERENCES users(id),
    approved_by         BIGINT        REFERENCES users(id),
    status              VARCHAR(30)   NOT NULL CHECK (status IN ('SUBMITTED', 'APPROVED', 'REJECTED')),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- 9. Audit Events (Immutable Append-Only Audit Trail)
CREATE TABLE audit_events (
    id                  BIGSERIAL PRIMARY KEY,
    correlation_id      VARCHAR(64)  NOT NULL,
    actor_email         VARCHAR(255) NOT NULL,
    actor_role          VARCHAR(30)  NOT NULL,
    event_type          VARCHAR(80)  NOT NULL,
    batch_id            BIGINT       REFERENCES food_batches(id),
    summary             TEXT         NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Enforce append-only immutability on audit_events at the DB level
CREATE OR REPLACE FUNCTION prevent_audit_events_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_events table is append-only and cannot be modified or deleted';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_events_immutable
BEFORE UPDATE OR DELETE ON audit_events
FOR EACH ROW EXECUTE FUNCTION prevent_audit_events_modification();

-- Performance Indexes
CREATE INDEX idx_food_batches_status         ON food_batches(status);
CREATE INDEX idx_drying_obs_batch_time       ON drying_observations(batch_id, time_min);
CREATE INDEX idx_kinetics_runs_batch         ON kinetics_model_runs(batch_id);
CREATE INDEX idx_ccp_logs_batch              ON batch_ccp_logs(batch_id);
CREATE INDEX idx_corrective_actions_batch    ON corrective_actions(batch_id);
CREATE INDEX idx_audit_events_batch_created  ON audit_events(batch_id, created_at DESC);
CREATE INDEX idx_audit_events_correlation    ON audit_events(correlation_id);

-- ============================================================================
-- Seed Data (Local Demo Accounts, Machine Profiles, Food Profiles)
-- ============================================================================

-- Demo Users (BCrypt strength 10: Admin@123 and Operator@123)
INSERT INTO users (email, password_hash, full_name, role) VALUES
    ('admin@dehydratwin.local',    '$2a$10$jiBss49VBXSzTrfUJtC8P.JlmvvPLzcou1NR/1dqp8SLdUlz69rca', 'System Owner Admin', 'OWNER_ADMIN'),
    ('operator@dehydratwin.local', '$2a$10$L4Wjl0mEMYXCRp0g5WLlyeUfqYqs4OZqn.RJ913CdczrZpS7w6O8q', 'Dryer Floor Operator', 'OPERATOR');

-- Demo Machine Profiles (2 Mechanical Dryers)
INSERT INTO machine_profiles (name, dryer_type, tray_count, max_temp_c, rated_power_kw, electricity_rate_lkr_per_kwh) VALUES
    ('Cabinet Tray Dryer A', 'ELECTRIC_TRAY_DRYER', 12, 80.0000, 2.5000, 45.00),
    ('Heat-Pump Dryer B',    'HEAT_PUMP_DRYER',     20, 60.0000, 1.8000, 45.00);

-- Demo Food Profiles (3 Commodities aligned with Mendeley Datasets)
INSERT INTO food_profiles (name, category, target_aw_max, max_safe_temp_c) VALUES
    ('Ginger Slices',   'VEGETABLE_SPICE', 0.6000, 65.0000),
    ('Beetroot Slices', 'VEGETABLE',       0.6000, 65.0000),
    ('Oyster Mushroom', 'MUSHROOM',        0.6000, 60.0000);

COMMIT;
