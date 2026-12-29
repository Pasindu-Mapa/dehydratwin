from __future__ import annotations

import numpy as np
from scipy.optimize import brentq

from app.kinetics_models import evaluate_model_at
from app.schemas import DryingSchedule, ScheduleStage

SCIENTIFIC_DISCLAIMER = (
    "Empirical thin-layer curve-fit schedule and constant-rated-power LKR electricity estimate "
    "are decision-support approximations only. Moisture Ratio (MR) is not Water Activity (aw); "
    "final batch safety release always requires a direct CCP Water Activity check."
)

MIN_DURATION_MIN = 30.0
MAX_DURATION_MIN = 1440.0


def estimate_drying_duration_min(
    best_model: str,
    best_params: dict[str, float],
    target_mr: float,
    t_obs_max: float,
) -> tuple[float, list[str]]:
    assumptions: list[str] = []

    def objective(t_scalar: float) -> float:
        val = float(evaluate_model_at(best_model, best_params, np.array([t_scalar], dtype=float))[0])
        return val - target_mr

    f_low = objective(1.0)
    f_high = objective(MAX_DURATION_MIN * 2.0)

    if f_low <= 0.0:
        est_min = max(MIN_DURATION_MIN, round(t_obs_max, 1))
        assumptions.append(
            f"Fitted curve reaches target MR ({target_mr:.2f}) very rapidly; floor duration {est_min:.1f} min applied."
        )
    elif f_high >= 0.0:
        est_min = MAX_DURATION_MIN
        assumptions.append(
            f"Extrapolated time to target MR ({target_mr:.2f}) exceeded 24 h; capped at {MAX_DURATION_MIN:.0f} min."
        )
    else:
        solved = float(brentq(objective, 1.0, MAX_DURATION_MIN * 2.0, xtol=1e-3))
        if solved < MIN_DURATION_MIN:
            est_min = MIN_DURATION_MIN
            assumptions.append(f"Minimum practical machine cycle of {MIN_DURATION_MIN:.0f} min applied.")
        elif solved > MAX_DURATION_MIN:
            est_min = MAX_DURATION_MIN
            assumptions.append(f"Cycle duration capped at {MAX_DURATION_MIN:.0f} min (24 h).")
        else:
            est_min = round(solved, 1)
            assumptions.append(
                f"Total duration solved from {best_model} curve for target MR = {target_mr:.2f}."
            )

    return est_min, assumptions


def build_schedule_and_cost(
    best_model: str,
    best_params: dict[str, float],
    t_obs_max: float,
    machine_max_temp_c: float,
    food_max_safe_temp_c: float,
    rated_power_kw: float,
    electricity_rate_lkr_per_kwh: float,
    target_mr: float = 0.10,
) -> tuple[DryingSchedule, float, str]:
    temp_cap_c = round(min(machine_max_temp_c, food_max_safe_temp_c), 2)
    total_min, assumptions = estimate_drying_duration_min(
        best_model=best_model,
        best_params=best_params,
        target_mr=target_mr,
        t_obs_max=t_obs_max,
    )

    assumptions.append(
        f"Stage temperatures strictly bounded by T_cap = min(machine={machine_max_temp_c:.1f} C, "
        f"food={food_max_safe_temp_c:.1f} C) = {temp_cap_c:.1f} C."
    )
    assumptions.append(
        "Electricity cost estimated via rated_power_kw * total_hours * electricity_rate_lkr_per_kwh "
        "(constant rated draw approximation)."
    )

    d1 = round(total_min * 0.15, 1)
    d2 = round(total_min * 0.60, 1)
    d3 = round(max(1.0, total_min - d1 - d2), 1)
    exact_total_min = round(d1 + d2 + d3, 1)

    t1 = min(temp_cap_c, max(1.0, round(temp_cap_c * 0.80, 1)))
    t2 = min(temp_cap_c, max(1.0, round(temp_cap_c * 0.95, 1)))
    t3 = min(temp_cap_c, max(1.0, round(temp_cap_c * 0.78, 1)))

    stages = [
        ScheduleStage(
            stageNumber=1,
            stageName="Gentle Warm-up",
            durationMin=d1,
            targetTempC=t1,
            purpose="Gradual thermal ramp to prevent outer-shell crusting (case hardening).",
        ),
        ScheduleStage(
            stageNumber=2,
            stageName="Main Drying",
            durationMin=d2,
            targetTempC=t2,
            purpose=f"Primary moisture removal safely below ceiling ({temp_cap_c:.1f} C).",
        ),
        ScheduleStage(
            stageNumber=3,
            stageName="Energy-Saving Finish",
            durationMin=d3,
            targetTempC=t3,
            purpose="Reduced-temperature conditioning to equilibrate core moisture and curb over-drying energy waste.",
        ),
    ]

    total_hours = round(exact_total_min / 60.0, 4)
    est_cost_lkr = round(rated_power_kw * (exact_total_min / 60.0) * electricity_rate_lkr_per_kwh, 2)

    schedule = DryingSchedule(
        tempCapC=temp_cap_c,
        totalDurationMin=exact_total_min,
        totalHours=total_hours,
        targetMr=target_mr,
        stages=stages,
        assumptions=assumptions,
    )
    return schedule, est_cost_lkr, SCIENTIFIC_DISCLAIMER
