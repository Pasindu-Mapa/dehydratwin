from __future__ import annotations

import math
from pathlib import Path

import pandas as pd
from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)

DATASETS_DIR = Path(__file__).resolve().parents[3] / "datasets"


def _load_csv_observations(filename: str) -> list[dict]:
    df = pd.read_csv(DATASETS_DIR / filename)
    return [
        {
            "timeMin": float(row["time_min"]),
            "moistureRatio": float(row["moisture_ratio"]),
            "weightG": float(row["weight_g"]),
            "tempC": float(row["temp_c"]),
        }
        for _, row in df.iterrows()
    ]


def test_health_endpoint():
    resp = client.get("/health", headers={"X-Correlation-Id": "pytest-cid-001"})
    assert resp.status_code == 200
    assert resp.headers["X-Correlation-Id"] == "pytest-cid-001"
    assert resp.json()["status"] == "ok"


def test_tc05_fit_ginger_dataset_returns_valid_metrics_residuals_and_safe_schedule():
    observations = _load_csv_observations("ginger.csv")
    payload = {
        "observations": observations,
        "machineMaxTempC": 80.0,
        "foodMaxSafeTempC": 65.0,
        "ratedPowerKw": 2.5,
        "electricityRateLkrPerKwh": 45.0,
        "targetMr": 0.10,
        "datasetLabel": "ginger",
    }

    resp = client.post("/ml/kinetics/fit", json=payload, headers={"X-Correlation-Id": "cid-tc05"})
    assert resp.status_code == 200
    assert resp.headers["X-Correlation-Id"] == "cid-tc05"

    data = resp.json()
    assert data["bestModel"] in {"Newton", "Page", "Henderson-Pabis", "Modified Page"}
    assert data["moistureRatioSource"] == "PROVIDED"
    assert 0.90 < data["r2"] <= 1.0
    assert math.isfinite(data["rmse"]) and data["rmse"] < 0.05
    assert math.isfinite(data["mae"]) and data["mae"] < 0.05
    assert len(data["models"]) == 4
    assert sum(1 for m in data["models"] if m["converged"]) >= 3
    assert len(data["residuals"]) == len(observations)
    assert len(data["fittedCurve"]) == 40

    # Safety temperature cap check: min(80.0, 65.0) = 65.0 C
    schedule = data["schedule"]
    assert schedule["tempCapC"] == 65.0
    assert len(schedule["stages"]) == 3
    for stage in schedule["stages"]:
        assert 0.0 < stage["targetTempC"] <= 65.0
        assert stage["durationMin"] > 0.0

    expected_cost = round(2.5 * (schedule["totalDurationMin"] / 60.0) * 45.0, 2)
    assert data["estCostLkr"] == expected_cost
    assert "Water Activity" in data["disclaimer"]


def test_beetroot_and_oyster_mushroom_presets_converge_cleanly():
    for filename, food_cap in (("beetroot.csv", 65.0), ("oyster_mushroom.csv", 60.0)):
        payload = {
            "observations": _load_csv_observations(filename),
            "machineMaxTempC": 80.0,
            "foodMaxSafeTempC": food_cap,
            "ratedPowerKw": 1.8,
            "electricityRateLkrPerKwh": 45.0,
            "datasetLabel": filename,
        }
        resp = client.post("/ml/kinetics/fit", json=payload)
        assert resp.status_code == 200
        body = resp.json()
        assert body["r2"] > 0.95
        assert body["schedule"]["tempCapC"] == food_cap
        assert all(s["targetTempC"] <= food_cap for s in body["schedule"]["stages"])


def test_weight_only_observations_derives_moisture_ratio_cleanly():
    weight_only = [
        {"timeMin": 0, "weightG": 200.0},
        {"timeMin": 30, "weightG": 145.0},
        {"timeMin": 60, "weightG": 102.0},
        {"timeMin": 90, "weightG": 72.0},
        {"timeMin": 120, "weightG": 52.0},
        {"timeMin": 180, "weightG": 32.0},
    ]
    payload = {
        "observations": weight_only,
        "machineMaxTempC": 60.0,
        "foodMaxSafeTempC": 65.0,
        "ratedPowerKw": 1.8,
        "electricityRateLkrPerKwh": 45.0,
    }

    resp = client.post("/ml/kinetics/fit", json=payload)
    assert resp.status_code == 200
    data = resp.json()
    assert data["moistureRatioSource"] == "DERIVED_FROM_WEIGHT"
    assert data["schedule"]["tempCapC"] == 60.0
    assert all(s["targetTempC"] <= 60.0 for s in data["schedule"]["stages"])


def test_tc06_too_few_observations_returns_422():
    payload = {
        "observations": [
            {"timeMin": 0, "moistureRatio": 1.0},
            {"timeMin": 30, "moistureRatio": 0.7},
            {"timeMin": 60, "moistureRatio": 0.4},
        ],
        "machineMaxTempC": 70.0,
        "foodMaxSafeTempC": 65.0,
        "ratedPowerKw": 2.0,
        "electricityRateLkrPerKwh": 45.0,
    }
    resp = client.post("/ml/kinetics/fit", json=payload)
    assert resp.status_code == 422


def test_tc06_duplicate_timestamps_or_constant_mr_returns_422():
    dup_payload = {
        "observations": [
            {"timeMin": 0, "moistureRatio": 1.0},
            {"timeMin": 30, "moistureRatio": 0.8},
            {"timeMin": 30, "moistureRatio": 0.75},
            {"timeMin": 60, "moistureRatio": 0.5},
            {"timeMin": 90, "moistureRatio": 0.3},
        ],
        "machineMaxTempC": 70.0,
        "foodMaxSafeTempC": 65.0,
        "ratedPowerKw": 2.0,
        "electricityRateLkrPerKwh": 45.0,
    }
    resp_dup = client.post("/ml/kinetics/fit", json=dup_payload)
    assert resp_dup.status_code == 422
    assert resp_dup.json()["errorCode"] == "KINETICS_VALIDATION_ERROR"

    const_payload = {
        "observations": [
            {"timeMin": t, "moistureRatio": 0.5} for t in (0, 20, 40, 60, 80)
        ],
        "machineMaxTempC": 70.0,
        "foodMaxSafeTempC": 65.0,
        "ratedPowerKw": 2.0,
        "electricityRateLkrPerKwh": 45.0,
    }
    resp_const = client.post("/ml/kinetics/fit", json=const_payload)
    assert resp_const.status_code == 422
