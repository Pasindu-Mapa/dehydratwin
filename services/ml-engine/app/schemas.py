from typing import Optional
from pydantic import BaseModel, Field


class ObservationPoint(BaseModel):
    timeMin: float = Field(..., ge=0.0, description="Elapsed drying time in minutes (>= 0)")
    moistureRatio: Optional[float] = Field(
        default=None, ge=0.0, le=1.5, description="Dimensionless Moisture Ratio (MR)"
    )
    weightG: Optional[float] = Field(
        default=None, ge=0.0, description="Measured sample mass in grams (>= 0)"
    )
    tempC: Optional[float] = Field(
        default=None, description="Observed drying chamber temperature in Celsius"
    )


class KineticsFitRequest(BaseModel):
    observations: list[ObservationPoint] = Field(
        ..., min_length=5, description="At least 5 time-series drying observations"
    )
    machineMaxTempC: float = Field(..., gt=0.0, description="Machine rated maximum temperature (C)")
    foodMaxSafeTempC: float = Field(..., gt=0.0, description="Food commodity maximum safe temperature (C)")
    ratedPowerKw: float = Field(..., gt=0.0, description="Dryer rated electrical power (kW)")
    electricityRateLkrPerKwh: float = Field(..., ge=0.0, description="Electricity tariff in LKR/kWh")
    targetMr: float = Field(default=0.10, gt=0.0, lt=1.0, description="Target final Moisture Ratio")
    datasetLabel: Optional[str] = Field(default=None, description="Dataset or preset identifier")


class ResidualPoint(BaseModel):
    timeMin: float
    observedMr: float
    predictedMr: float
    residual: float


class CurvePoint(BaseModel):
    timeMin: float
    predictedMr: float


class ModelFitResult(BaseModel):
    modelName: str
    converged: bool
    parameters: dict[str, float] = Field(default_factory=dict)
    r2: Optional[float] = None
    rmse: Optional[float] = None
    mae: Optional[float] = None
    residuals: list[ResidualPoint] = Field(default_factory=list)
    fittedCurve: list[CurvePoint] = Field(default_factory=list)
    errorMessage: Optional[str] = None


class ScheduleStage(BaseModel):
    stageNumber: int
    stageName: str
    durationMin: float
    targetTempC: float
    purpose: str


class DryingSchedule(BaseModel):
    tempCapC: float
    totalDurationMin: float
    totalHours: float
    targetMr: float
    stages: list[ScheduleStage]
    assumptions: list[str]


class KineticsFitResponse(BaseModel):
    bestModel: str
    bestParams: dict[str, float]
    r2: float
    rmse: float
    mae: float
    moistureRatioSource: str
    datasetLabel: Optional[str] = None
    models: list[ModelFitResult]
    residuals: list[ResidualPoint]
    fittedCurve: list[CurvePoint]
    schedule: DryingSchedule
    estCostLkr: float
    disclaimer: str
