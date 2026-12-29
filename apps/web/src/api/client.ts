import axios, { AxiosError } from 'axios';
import type {
  ApiResponse,
  AuditEvent,
  AuthResponse,
  BatchDetail,
  BatchStatus,
  BatchSummary,
  CcpLog,
  CorrectiveAction,
  CreateBatchRequest,
  DryingObservation,
  ErrorResponse,
  FoodProfile,
  FoodProfileRequest,
  KineticsRun,
  LoginRequest,
  MachineProfile,
  MachineProfileRequest,
  ParsedApiError,
  PresetDatasetInfo,
  PublicTrace,
  RegisterRequest,
  UserResponse,
} from '../types/api';

export const TOKEN_STORAGE_KEY = 'dehydratwin_jwt_token';

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL?.toString().replace(/\/+$/, '') ||
  'http://localhost:8080';

let onUnauthorizedCallback: (() => void) | null = null;

export function registerUnauthorizedHandler(handler: () => void) {
  onUnauthorizedCallback = handler;
}

export const http = axios.create({
  baseURL: API_BASE_URL,
  timeout: 25000,
});

http.interceptors.request.use((config) => {
  const url = config.url ?? '';
  const isPublicTrace = url.includes('/api/v1/public/trace/');
  const isLogin = url.includes('/api/v1/auth/login');
  if (!isPublicTrace && !isLogin) {
    const token = localStorage.getItem(TOKEN_STORAGE_KEY);
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
  }
  return config;
});

http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ErrorResponse>) => {
    const status = error.response?.status;
    const url = error.config?.url ?? '';
    const isAuthLogin = url.includes('/api/v1/auth/login');
    const isPublicTrace = url.includes('/api/v1/public/trace/');
    if (status === 401 && !isAuthLogin && !isPublicTrace) {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
      if (onUnauthorizedCallback) {
        onUnauthorizedCallback();
      }
    }
    return Promise.reject(error);
  },
);

export function extractApiError(error: unknown): ParsedApiError {
  if (axios.isAxiosError<ErrorResponse>(error)) {
    const data = error.response?.data;
    if (data && typeof data === 'object' && 'message' in data) {
      return {
        status: data.status ?? error.response?.status ?? 0,
        errorCode: data.errorCode ?? 'API_ERROR',
        message: data.message,
        fieldErrors: data.fieldErrors ?? null,
        correlationId: data.correlationId ?? null,
      };
    }
    if (!error.response) {
      return {
        status: 0,
        errorCode: 'NETWORK_ERROR',
        message: 'Cannot reach the Core API server. Verify Spring Boot is running on port 8080.',
        fieldErrors: null,
        correlationId: null,
      };
    }
    return {
      status: error.response.status,
      errorCode: 'HTTP_ERROR',
      message: error.message || 'Request failed',
      fieldErrors: null,
      correlationId: null,
    };
  }
  return {
    status: 0,
    errorCode: 'UNKNOWN_ERROR',
    message: error instanceof Error ? error.message : 'An unexpected error occurred',
    fieldErrors: null,
    correlationId: null,
  };
}

export const authApi = {
  async login(payload: LoginRequest): Promise<AuthResponse> {
    const { data } = await http.post<ApiResponse<AuthResponse>>('/api/v1/auth/login', payload);
    return data.data;
  },
  async me(): Promise<UserResponse> {
    const { data } = await http.get<ApiResponse<UserResponse>>('/api/v1/auth/me');
    return data.data;
  },
  async register(payload: RegisterRequest): Promise<UserResponse> {
    const { data } = await http.post<ApiResponse<UserResponse>>('/api/v1/auth/register', payload);
    return data.data;
  },
};

export const profileApi = {
  async listMachines(): Promise<MachineProfile[]> {
    const { data } = await http.get<ApiResponse<MachineProfile[]>>('/api/v1/machines');
    return data.data;
  },
  async createMachine(payload: MachineProfileRequest): Promise<MachineProfile> {
    const { data } = await http.post<ApiResponse<MachineProfile>>('/api/v1/machines', payload);
    return data.data;
  },
  async updateMachine(id: number, payload: MachineProfileRequest): Promise<MachineProfile> {
    const { data } = await http.put<ApiResponse<MachineProfile>>(`/api/v1/machines/${id}`, payload);
    return data.data;
  },
  async listFoods(): Promise<FoodProfile[]> {
    const { data } = await http.get<ApiResponse<FoodProfile[]>>('/api/v1/foods');
    return data.data;
  },
  async createFood(payload: FoodProfileRequest): Promise<FoodProfile> {
    const { data } = await http.post<ApiResponse<FoodProfile>>('/api/v1/foods', payload);
    return data.data;
  },
  async updateFood(id: number, payload: FoodProfileRequest): Promise<FoodProfile> {
    const { data } = await http.put<ApiResponse<FoodProfile>>(`/api/v1/foods/${id}`, payload);
    return data.data;
  },
};

export const batchApi = {
  async list(status?: BatchStatus | 'ALL'): Promise<BatchSummary[]> {
    const params = status && status !== 'ALL' ? { status } : undefined;
    const { data } = await http.get<ApiResponse<BatchSummary[]>>('/api/v1/batches', { params });
    return data.data;
  },
  async create(payload: CreateBatchRequest): Promise<BatchSummary> {
    const { data } = await http.post<ApiResponse<BatchSummary>>('/api/v1/batches', payload);
    return data.data;
  },
  async getDetail(id: number): Promise<BatchDetail> {
    const { data } = await http.get<ApiResponse<BatchDetail>>(`/api/v1/batches/${id}`);
    return data.data;
  },
  async updateStatus(id: number, status: 'DRYING' | 'QA_CHECK'): Promise<BatchSummary> {
    const { data } = await http.patch<ApiResponse<BatchSummary>>(`/api/v1/batches/${id}/status`, {
      status,
    });
    return data.data;
  },
};

export const kineticsApi = {
  async listPresets(): Promise<PresetDatasetInfo[]> {
    const { data } = await http.get<ApiResponse<PresetDatasetInfo[]>>('/api/v1/kinetics/presets');
    return data.data;
  },
  async fit(
    batchId: number,
    options: { preset?: string; file?: File; targetMr?: number },
  ): Promise<KineticsRun> {
    const formData = new FormData();
    if (options.preset) {
      formData.append('preset', options.preset);
    }
    if (options.file) {
      formData.append('file', options.file);
    }
    if (options.targetMr !== undefined && !Number.isNaN(options.targetMr)) {
      formData.append('targetMr', String(options.targetMr));
    }
    // Intentionally omit manual Content-Type so browser/Axios appends multipart boundary.
    const { data } = await http.post<ApiResponse<KineticsRun>>(
      `/api/v1/batches/${batchId}/kinetics/fit`,
      formData,
    );
    return data.data;
  },
  async history(batchId: number): Promise<{
    batchId: number;
    batchCode: string;
    observations: DryingObservation[];
    runs: KineticsRun[];
  }> {
    const { data } = await http.get<
      ApiResponse<{
        batchId: number;
        batchCode: string;
        observations: DryingObservation[];
        runs: KineticsRun[];
      }>
    >(`/api/v1/batches/${batchId}/kinetics`);
    return data.data;
  },
};

export const haccpApi = {
  async recordCcpCheck(
    batchId: number,
    payload: { measuredAw: number; measuredTempC?: number },
  ): Promise<CcpLog> {
    const { data } = await http.post<ApiResponse<CcpLog>>(
      `/api/v1/batches/${batchId}/ccp-check`,
      payload,
    );
    return data.data;
  },
  async submitCorrectiveAction(
    batchId: number,
    payload: { ccpLogId?: number; actionTaken: string; retestAw?: number },
  ): Promise<CorrectiveAction> {
    const { data } = await http.post<ApiResponse<CorrectiveAction>>(
      `/api/v1/batches/${batchId}/corrective-actions`,
      payload,
    );
    return data.data;
  },
  async approve(
    batchId: number,
    payload: { decision: 'PASSED' | 'REJECTED'; correctiveActionId?: number },
  ): Promise<CorrectiveAction> {
    const { data } = await http.post<ApiResponse<CorrectiveAction>>(
      `/api/v1/batches/${batchId}/approve`,
      payload,
    );
    return data.data;
  },
};

export const auditApi = {
  async list(filters?: { batchId?: string; eventType?: string }): Promise<AuditEvent[]> {
    const params: Record<string, string> = {};
    if (filters?.batchId?.trim()) params.batchId = filters.batchId.trim();
    if (filters?.eventType?.trim()) params.eventType = filters.eventType.trim();
    const { data } = await http.get<ApiResponse<AuditEvent[]>>('/api/v1/audit-events', { params });
    return data.data;
  },
};

export const publicTraceApi = {
  async getByToken(qrToken: string): Promise<PublicTrace> {
    const { data } = await http.get<ApiResponse<PublicTrace>>(
      `/api/v1/public/trace/${encodeURIComponent(qrToken)}`,
    );
    return data.data;
  },
};

export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleString('en-GB', {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatNum(value: number | null | undefined, digits = 2): string {
  if (value === null || value === undefined || Number.isNaN(Number(value))) return '—';
  return Number(value).toFixed(digits);
}
