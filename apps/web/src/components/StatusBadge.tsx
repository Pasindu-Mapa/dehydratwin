import type { BatchStatus, CorrectiveActionStatus } from '../types/api';

const BATCH_STATUS_STYLES: Record<BatchStatus, string> = {
  PLANNED: 'bg-slate-100 text-slate-700 ring-slate-200',
  DRYING: 'bg-sky-50 text-sky-700 ring-sky-200',
  QA_CHECK: 'bg-indigo-50 text-indigo-700 ring-indigo-200',
  HOLD: 'bg-amber-50 text-amber-800 ring-amber-300',
  PASSED: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  REJECTED: 'bg-rose-50 text-rose-700 ring-rose-200',
};

const CA_STATUS_STYLES: Record<CorrectiveActionStatus, string> = {
  SUBMITTED: 'bg-amber-50 text-amber-800 ring-amber-200',
  APPROVED: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  REJECTED: 'bg-rose-50 text-rose-700 ring-rose-200',
};

export function StatusBadge({ status }: { status: BatchStatus }) {
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${BATCH_STATUS_STYLES[status]}`}
    >
      {status.replace('_', ' ')}
    </span>
  );
}

export function CaStatusBadge({ status }: { status: CorrectiveActionStatus }) {
  return (
    <span
      className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-semibold ring-1 ring-inset ${CA_STATUS_STYLES[status]}`}
    >
      {status}
    </span>
  );
}
