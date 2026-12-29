import { AlertTriangle, CheckCircle2, Flame, ShieldCheck, XCircle } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { extractApiError, formatDateTime, formatNum, publicTraceApi } from '../api/client';
import type { ParsedApiError, PublicTrace } from '../types/api';

export function PublicTracePage() {
  const { qrToken } = useParams<{ qrToken: string }>();
  const [trace, setTrace] = useState<PublicTrace | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<ParsedApiError | null>(null);

  useEffect(() => {
    if (!qrToken) return;
    let active = true;
    setLoading(true);
    setError(null);
    publicTraceApi
      .getByToken(qrToken)
      .then((data) => {
        if (active) setTrace(data);
      })
      .catch((err) => {
        if (active) setError(extractApiError(err));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [qrToken]);

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 p-4">
        <div className="text-sm font-medium text-slate-600">Verifying batch QR record...</div>
      </div>
    );
  }

  if (error || !trace) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 p-4">
        <div className="w-full max-w-md rounded-2xl border border-rose-200 bg-white p-8 text-center shadow-sm">
          <XCircle className="mx-auto h-10 w-10 text-rose-600" />
          <h1 className="mt-3 text-lg font-bold text-slate-900">Batch Record Not Found</h1>
          <p className="mt-1 text-sm text-slate-600">
            {error?.status === 404
              ? 'This QR traceability token does not match any batch record.'
              : error?.message || 'Unable to load traceability record.'}
          </p>
        </div>
      </div>
    );
  }

  const isPassed = trace.status === 'PASSED';
  const isHold = trace.status === 'HOLD';
  const isRejected = trace.status === 'REJECTED';

  const bannerCls = isPassed
    ? 'border-emerald-200 bg-emerald-600 text-white'
    : isHold
      ? 'border-amber-300 bg-amber-500 text-white'
      : isRejected
        ? 'border-rose-300 bg-rose-600 text-white'
        : 'border-sky-200 bg-sky-600 text-white';

  return (
    <div className="min-h-screen bg-gradient-to-b from-slate-100 to-slate-50 px-4 py-10">
      <div className="mx-auto w-full max-w-lg overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-lg">
        {/* Status Banner */}
        <div className={`p-6 ${bannerCls}`}>
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider opacity-90">
              <Flame className="h-4 w-4" />
              DehydraTwin Traceability
            </div>
            <span className="rounded-full bg-white/20 px-2.5 py-0.5 text-xs font-bold">
              Public Verified View
            </span>
          </div>
          <div className="mt-4 flex items-center gap-3">
            {isPassed ? (
              <CheckCircle2 className="h-9 w-9 shrink-0" />
            ) : isHold ? (
              <AlertTriangle className="h-9 w-9 shrink-0" />
            ) : isRejected ? (
              <XCircle className="h-9 w-9 shrink-0" />
            ) : (
              <ShieldCheck className="h-9 w-9 shrink-0" />
            )}
            <div>
              <div className="text-2xl font-bold tracking-tight">
                STATUS: {trace.status.replace('_', ' ')}
              </div>
              <div className="font-mono text-xs opacity-90">{trace.batchCode}</div>
            </div>
          </div>
        </div>

        {/* Details */}
        <div className="space-y-5 p-6">
          <dl className="grid grid-cols-2 gap-4 text-sm">
            <div>
              <dt className="text-xs font-medium text-slate-500">Commodity</dt>
              <dd className="font-bold text-slate-900">{trace.foodName}</dd>
            </div>
            <div>
              <dt className="text-xs font-medium text-slate-500">Category</dt>
              <dd className="font-medium text-slate-800">{trace.foodCategory}</dd>
            </div>
            <div>
              <dt className="text-xs font-medium text-slate-500">Dryer Equipment</dt>
              <dd className="font-medium text-slate-800">{trace.machineName}</dd>
            </div>
            <div>
              <dt className="text-xs font-medium text-slate-500">Drying Method</dt>
              <dd className="font-medium text-slate-800">{trace.dryerType}</dd>
            </div>
            <div>
              <dt className="text-xs font-medium text-slate-500">Batch Weight</dt>
              <dd className="font-medium text-slate-800">{formatNum(trace.batchWeightKg, 1)} kg</dd>
            </div>
            <div>
              <dt className="text-xs font-medium text-slate-500">Production Date</dt>
              <dd className="font-medium text-slate-800">{formatDateTime(trace.createdAt)}</dd>
            </div>
          </dl>

          {/* Safety Highlight */}
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <h2 className="text-xs font-bold uppercase tracking-wide text-slate-600">
              Water Activity (aw) HACCP Summary
            </h2>
            <div className="mt-3 grid grid-cols-2 gap-3">
              <div>
                <div className="text-[11px] text-slate-500">Safe CCP Limit</div>
                <div className="text-lg font-bold text-slate-900">
                  &le; {formatNum(trace.targetAwMax, 4)}
                </div>
              </div>
              <div>
                <div className="text-[11px] text-slate-500">Latest Verified Reading</div>
                <div
                  className={`text-lg font-bold ${
                    trace.isCompliant === true
                      ? 'text-emerald-700'
                      : trace.isCompliant === false
                        ? 'text-amber-700'
                        : 'text-slate-500'
                  }`}
                >
                  {trace.latestMeasuredAw !== null ? formatNum(trace.latestMeasuredAw, 4) : 'Pending'}
                </div>
              </div>
            </div>
            <div className="mt-3 flex flex-wrap gap-2 text-[11px]">
              <span className="rounded-full bg-white px-2.5 py-0.5 font-semibold text-slate-700 ring-1 ring-slate-200">
                Corrective Action Completed: {trace.correctiveActionCompleted ? 'Yes' : 'Not Required / No'}
              </span>
              {trace.lastCheckedAt && (
                <span className="rounded-full bg-white px-2.5 py-0.5 text-slate-600 ring-1 ring-slate-200">
                  Checked: {formatDateTime(trace.lastCheckedAt)}
                </span>
              )}
            </div>
          </div>

          <p className="rounded-lg bg-slate-50 p-3 text-center text-[11px] text-slate-500">
            {trace.disclaimer}
          </p>
        </div>
      </div>
    </div>
  );
}
