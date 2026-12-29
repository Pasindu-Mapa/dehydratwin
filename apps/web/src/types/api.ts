export type Role = 'OPERATOR' | 'OWNER_ADMIN';

export type BatchStatus =
  | 'PLANNED'
  | 'DRYING'
  | 'QA_CHECK'
  | 'PASSED'
  | 'HOLD'
  | 'REJECTED';

export type CorrectiveActionStatus = 'SUBMITTED' | 'APPROVED' | 'REJECTED';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  correlationId: string;
  timestamp: string;
}

export interface ErrorResponse {
  success: false;
  status: number;
  errorCode: string;
  message: string;
  fieldErrors: Record<string, string> | null;
  correlationId: string;
  timestamp: string;
}

export interface ParsedApiError {
  status: number;
  errorCode: string;
  message: string;
  fieldErrors: Record<string, string> | null;
  correlationId: string | null;
}

export interface UserResponse {
  id: number;
  email: string;
  fullName: string;
  role: Role;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInMs: number;
  user: UserResponse;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  fullName: string;
  role: Role;
}

export interface MachineProfile {
  id: number;
  name: string;
  dryerType: string;
  trayCount: number;
  maxTempC: number;
  ratedPowerKw: number;
  electricityRateLkrPerKwh: number;
}

export interface MachineProfileRequest {
  name: string;
  dryerType: string;
  trayCount: number;
  maxTempC: number;
  ratedPowerKw: number;
  electricityRateLkrPerKwh: number;
}

export interface FoodProfile {
  id: number;
  name: string;
  category: string;
  targetAwMax: number;
  maxSafeTempC: number;
}

export interface FoodProfileRequest {
  name: string;
  category: string;
  targetAwMax: number;
  maxSafeTempC: number;
}

export interface BatchSummary {
  id: number;
  batchCode: string;
  status: BatchStatus;
  batchWeightKg: number;
  qrToken: string;
  foodProfileId: number;
  foodName: string;
  targetAwMax: number;
  machineId: number;
  machineName: string;
  createdByEmail: string;
  createdAt: string;
}

export interface CreateBatchRequest {
  foodProfileId: number;
  machineId: number;
  batchWeightKg: number;
}

export interface PresetDatasetInfo {
  key: string;
  label: string;
  commodity: string;
  referenceDoi: string;
  provenance: string;
  filename: string;
}

export interface ResidualPoint {
  timeMin: number;
  observedMr: number;
  predictedMr: number;
  residual: number;
}

export interface CurvePoint {
  timeMin: number;
  predictedMr: number;
}

export interface ModelFitResult {
  modelName: string;
  converged: boolean;
  parameters: Record<string, number>;
  r2: number | null;
  rmse: number | null;
  mae: number | null;
  residuals: ResidualPoint[];
  fittedCurve: CurvePoint[];
  errorMessage: string | null;
}

export interface KineticsParamsPayload {
  bestParams: Record<string, number>;
  moistureRatioSource: string;
  datasetLabel: string | null;
  models: ModelFitResult[];
  residuals: ResidualPoint[];
  fittedCurve: CurvePoint[];
}

export interface ScheduleStage {
  stageNumber: number;
  stageName: string;
  durationMin: number;
  targetTempC: number;
  purpose: string;
}

export interface DryingSchedulePayload {
  tempCapC: number;
  totalDurationMin: number;
  totalHours: number;
  targetMr: number;
  stages: ScheduleStage[];
  assumptions: string[];
  disclaimer?: string;
}

export interface KineticsRun {
  id: number;
  batchId: number;
  bestModel: string;
  params: KineticsParamsPayload;
  r2: number;
  rmse: number;
  mae: number;
  schedule: DryingSchedulePayload;
  estCostLkr: number;
  createdAt: string;
}

export interface DryingObservation {
  timeMin: number;
  moistureRatio: number | null;
  weightG: number | null;
  tempC: number | null;
}

export interface CcpLog {
  id: number;
  batchId: number;
  measuredAw: number;
  measuredTempC: number | null;
  limitAw: number;
  isCompliant: boolean;
  recordedByEmail: string;
  resultingBatchStatus: BatchStatus;
  createdAt: string;
}

export interface CorrectiveAction {
  id: number;
  batchId: number;
  ccpLogId: number;
  actionTaken: string;
  retestAw: number | null;
  status: CorrectiveActionStatus;
  submittedByEmail: string;
  approvedByEmail: string | null;
  currentBatchStatus: BatchStatus;
  createdAt: string;
}

export interface AuditEvent {
  id: number;
  correlationId: string;
  actorEmail: string;
  actorRole: string;
  eventType: string;
  batchId: number | null;
  summary: string;
  createdAt: string;
}

export interface BatchDetail {
  id: number;
  batchCode: string;
  status: BatchStatus;
  batchWeightKg: number;
  qrToken: string;
  foodProfile: FoodProfile;
  machine: MachineProfile;
  createdByEmail: string;
  createdByName: string;
  createdAt: string;
  kineticsRuns: KineticsRun[];
  ccpLogs: CcpLog[];
  correctiveActions: CorrectiveAction[];
  auditEvents: AuditEvent[];
}

export interface PublicTrace {
  batchCode: string;
  foodName: string;
  foodCategory: string;
  machineName: string;
  dryerType: string;
  status: BatchStatus;
  batchWeightKg: number;
  targetAwMax: number;
  latestMeasuredAw: number | null;
  isCompliant: boolean | null;
  correctiveActionCompleted: boolean;
  createdAt: string;
  lastCheckedAt: string | null;
  disclaimer: string;
}
