from __future__ import annotations

import math
from dataclasses import dataclass
from typing import Callable

import numpy as np
from scipy.optimize import curve_fit

from app.schemas import CurvePoint, ModelFitResult, ObservationPoint, ResidualPoint


class KineticsValidationError(ValueError):
    """Raised when input observations are invalid or no kinetics model converges."""


def newton_model(t: np.ndarray, k: float) -> np.ndarray:
    return np.exp(-k * t)


def page_model(t: np.ndarray, k: float, n: float) -> np.ndarray:
    safe_t = np.maximum(t, 0.0)
    return np.exp(-k * np.power(safe_t, n))


def henderson_pabis_model(t: np.ndarray, a: float, k: float) -> np.ndarray:
    return a * np.exp(-k * t)


def modified_page_model(t: np.ndarray, k: float, n: float) -> np.ndarray:
    safe_t = np.maximum(t, 0.0)
    return np.exp(-np.power(k * safe_t, n))


@dataclass(frozen=True)
class ModelSpec:
    name: str
    func: Callable[..., np.ndarray]
    param_names: tuple[str, ...]
    p0: tuple[float, ...]
    lower_bounds: tuple[float, ...]
    upper_bounds: tuple[float, ...]


MODEL_SPECS: tuple[ModelSpec, ...] = (
    ModelSpec(
        name="Newton",
        func=newton_model,
        param_names=("k",),
        p0=(0.015,),
        lower_bounds=(1e-6,),
        upper_bounds=(2.0,),
    ),
    ModelSpec(
        name="Page",
        func=page_model,
        param_names=("k", "n"),
        p0=(0.015, 1.0),
        lower_bounds=(1e-6, 0.1),
        upper_bounds=(2.0, 4.0),
    ),
    ModelSpec(
        name="Henderson-Pabis",
        func=henderson_pabis_model,
        param_names=("a", "k"),
        p0=(1.0, 0.015),
        lower_bounds=(0.1, 1e-6),
        upper_bounds=(1.5, 2.0),
    ),
    ModelSpec(
        name="Modified Page",
        func=modified_page_model,
        param_names=("k", "n"),
        p0=(0.015, 1.0),
        lower_bounds=(1e-6, 0.1),
        upper_bounds=(2.0, 4.0),
    ),
)

MODEL_LOOKUP: dict[str, ModelSpec] = {spec.name: spec for spec in MODEL_SPECS}


def prepare_time_and_mr(
    observations: list[ObservationPoint],
) -> tuple[np.ndarray, np.ndarray, str]:
    if len(observations) < 5:
        raise KineticsValidationError("At least 5 observations are required for curve fitting.")

    for idx, obs in enumerate(observations):
        if not math.isfinite(obs.timeMin) or obs.timeMin < 0.0:
            raise KineticsValidationError(f"Invalid timeMin at observation index {idx}.")

    sorted_obs = sorted(observations, key=lambda o: o.timeMin)
    times = np.array([o.timeMin for o in sorted_obs], dtype=float)

    if np.any(np.diff(times) <= 0.0):
        raise KineticsValidationError("Duplicate timeMin values detected; timestamps must be unique.")

    all_have_mr = all(
        o.moistureRatio is not None and math.isfinite(o.moistureRatio) for o in sorted_obs
    )
    all_have_weight = all(
        o.weightG is not None and math.isfinite(o.weightG) for o in sorted_obs
    )

    if all_have_mr:
        mr = np.array([float(o.moistureRatio) for o in sorted_obs], dtype=float)
        if np.any((mr < 0.0) | (mr > 1.5)):
            raise KineticsValidationError("moistureRatio values must lie within [0.0, 1.5].")
        source = "PROVIDED"
    elif all_have_weight:
        weights = np.array([float(o.weightG) for o in sorted_obs], dtype=float)
        if np.any(weights < 0.0):
            raise KineticsValidationError("weightG values must be non-negative.")
        w0 = float(weights[0])
        w_min = float(np.min(weights))
        span = w0 - w_min
        if span <= 1e-6:
            raise KineticsValidationError(
                "Cannot derive Moisture Ratio from weightG: initial weight must exceed final weight."
            )
        mr = (weights - w_min) / span
        if np.any((mr < 0.0) | (mr > 1.5)):
            raise KineticsValidationError(
                "Derived Moisture Ratio out of bounds [0.0, 1.5]; verify initial weightG is the maximum."
            )
        source = "DERIVED_FROM_WEIGHT"
    else:
        raise KineticsValidationError(
            "Every observation row must consistently include either moistureRatio or weightG."
        )

    ss_tot = float(np.sum((mr - np.mean(mr)) ** 2))
    if not math.isfinite(ss_tot) or ss_tot <= 1e-12:
        raise KineticsValidationError(
            "Moisture Ratio observations have zero variance; cannot fit a drying curve."
        )

    return times, mr, source


def evaluate_model_at(model_name: str, params: dict[str, float], t_values: np.ndarray) -> np.ndarray:
    spec = MODEL_LOOKUP[model_name]
    ordered_args = [params[p] for p in spec.param_names]
    return spec.func(t_values, *ordered_args)


def fit_all_models(
    observations: list[ObservationPoint],
    curve_grid_points: int = 40,
) -> tuple[ModelFitResult, list[ModelFitResult], str, float]:
    times, mr_obs, mr_source = prepare_time_and_mr(observations)
    ss_tot = float(np.sum((mr_obs - np.mean(mr_obs)) ** 2))
    t_max = float(np.max(times))
    grid_t = np.linspace(0.0, max(t_max, 1.0), curve_grid_points)

    results: list[ModelFitResult] = []

    for spec in MODEL_SPECS:
        try:
            popt, _ = curve_fit(
                spec.func,
                times,
                mr_obs,
                p0=spec.p0,
                bounds=(spec.lower_bounds, spec.upper_bounds),
                maxfev=10000,
            )
            if not np.all(np.isfinite(popt)):
                raise ValueError("Non-finite fitted parameters")

            y_pred = spec.func(times, *popt)
            if not np.all(np.isfinite(y_pred)):
                raise ValueError("Non-finite predicted MR values")

            residuals_arr = mr_obs - y_pred
            ss_res = float(np.sum(residuals_arr ** 2))
            r2 = 1.0 - (ss_res / ss_tot)
            rmse = float(np.sqrt(np.mean(residuals_arr ** 2)))
            mae = float(np.mean(np.abs(residuals_arr)))

            if not (math.isfinite(r2) and math.isfinite(rmse) and math.isfinite(mae)):
                raise ValueError("Non-finite goodness-of-fit metrics")

            param_dict = {
                name: round(float(val), 6) for name, val in zip(spec.param_names, popt)
            }
            residual_points = [
                ResidualPoint(
                    timeMin=round(float(t), 4),
                    observedMr=round(float(obs), 6),
                    predictedMr=round(float(pred), 6),
                    residual=round(float(res), 6),
                )
                for t, obs, pred, res in zip(times, mr_obs, y_pred, residuals_arr)
            ]
            grid_pred = np.clip(spec.func(grid_t, *popt), 0.0, 1.5)
            curve_points = [
                CurvePoint(
                    timeMin=round(float(gt), 4),
                    predictedMr=round(float(gp), 6),
                )
                for gt, gp in zip(grid_t, grid_pred)
            ]

            results.append(
                ModelFitResult(
                    modelName=spec.name,
                    converged=True,
                    parameters=param_dict,
                    r2=round(r2, 6),
                    rmse=round(rmse, 6),
                    mae=round(mae, 6),
                    residuals=residual_points,
                    fittedCurve=curve_points,
                )
            )
        except Exception as exc:  # noqa: BLE001
            results.append(
                ModelFitResult(
                    modelName=spec.name,
                    converged=False,
                    errorMessage=str(exc),
                )
            )

    converged = [r for r in results if r.converged and r.rmse is not None]
    if not converged:
        raise KineticsValidationError(
            "None of the thin-layer drying models converged on the supplied dataset."
        )

    # Objective selection: lowest RMSE wins; ties within 1e-6 prefer fewer parameters to limit overfitting
    best = min(
        converged,
        key=lambda r: (round(float(r.rmse), 6), len(r.parameters)),
    )
    return best, results, mr_source, t_max
