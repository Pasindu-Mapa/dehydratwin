from __future__ import annotations

import uuid
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app.kinetics_models import KineticsValidationError, fit_all_models
from app.schedule import build_schedule_and_cost
from app.schemas import KineticsFitRequest, KineticsFitResponse

CORRELATION_HEADER = "X-Correlation-Id"

app = FastAPI(
    title="DehydraTwin Scientific Drying Kinetics Engine",
    version="0.1.0",
    description="Thin-layer convective drying nonlinear curve fitting (SciPy) & 3-stage machine schedule optimizer.",
)


@app.middleware("http")
async def correlation_id_middleware(request: Request, call_next):
    incoming_cid = request.headers.get(CORRELATION_HEADER, "").strip()
    cid = incoming_cid if incoming_cid else str(uuid.uuid4())
    request.state.correlation_id = cid
    response = await call_next(request)
    response.headers[CORRELATION_HEADER] = cid
    return response


@app.exception_handler(KineticsValidationError)
async def handle_kinetics_validation_error(request: Request, exc: KineticsValidationError):
    cid = getattr(request.state, "correlation_id", str(uuid.uuid4()))
    return JSONResponse(
        status_code=422,
        headers={CORRELATION_HEADER: cid},
        content={
            "detail": str(exc),
            "errorCode": "KINETICS_VALIDATION_ERROR",
            "correlationId": cid,
        },
    )


@app.get("/health")
def health_check():
    return {
        "status": "ok",
        "service": "dehydratwin-ml-engine",
        "models": ["Newton", "Page", "Henderson-Pabis", "Modified Page"],
    }


@app.post("/ml/kinetics/fit", response_model=KineticsFitResponse)
def fit_drying_kinetics(payload: KineticsFitRequest) -> KineticsFitResponse:
    best, all_models, mr_source, t_obs_max = fit_all_models(payload.observations)
    schedule, est_cost_lkr, disclaimer = build_schedule_and_cost(
        best_model=best.modelName,
        best_params=best.parameters,
        t_obs_max=t_obs_max,
        machine_max_temp_c=payload.machineMaxTempC,
        food_max_safe_temp_c=payload.foodMaxSafeTempC,
        rated_power_kw=payload.ratedPowerKw,
        electricity_rate_lkr_per_kwh=payload.electricityRateLkrPerKwh,
        target_mr=payload.targetMr,
    )

    return KineticsFitResponse(
        bestModel=best.modelName,
        bestParams=best.parameters,
        r2=float(best.r2),
        rmse=float(best.rmse),
        mae=float(best.mae),
        moistureRatioSource=mr_source,
        datasetLabel=payload.datasetLabel,
        models=all_models,
        residuals=best.residuals,
        fittedCurve=best.fittedCurve,
        schedule=schedule,
        estCostLkr=est_cost_lkr,
        disclaimer=disclaimer,
    )
