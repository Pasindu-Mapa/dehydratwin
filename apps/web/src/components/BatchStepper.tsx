import { AlertTriangle, Check, XCircle } from 'lucide-react';
import type { BatchStatus } from '../types/api';

const STEPS: { key: BatchStatus; label: string }[] = [
  { key: 'PLANNED', label: 'Planned' },
  { key: 'DRYING', label: 'Drying' },
  { key: 'QA_CHECK', label: 'QA Check (aw)' },
  { key: 'PASSED', label: 'Released' },
];

export function BatchStepper({ status }: { status: BatchStatus }) {
  const activeIndex =
    status === 'PLANNED'
      ? 0
      : status === 'DRYING'
        ? 1
        : status === 'QA_CHECK'
          ? 2
          : 3;

  return (
    <div className="w-full">
      <div className="flex items-center justify-between gap-2">
        {STEPS.map((step, idx) => {
          const isLast = idx === STEPS.length - 1;
          const isHold = isLast && status === 'HOLD';
          const isRejected = isLast && status === 'REJECTED';
          const isCompleted =
            idx < activeIndex || (isLast && status === 'PASSED');
          const isCurrent = idx === activeIndex && !isHold && !isRejected && status !== 'PASSED';

          let circleCls = 'border-slate-300 bg-white text-slate-400';
          let labelText = step.label;
          if (isHold) {
            circleCls = 'border-amber-500 bg-amber-500 text-white';
            labelText = 'HOLD (Breach)';
          } else if (isRejected) {
            circleCls = 'border-rose-600 bg-rose-600 text-white';
            labelText = 'Rejected';
          } else if (isCompleted) {
            circleCls = 'border-emerald-600 bg-emerald-600 text-white';
          } else if (isCurrent) {
            circleCls = 'border-teal-600 bg-teal-600 text-white ring-4 ring-teal-100';
          }

          return (
            <div key={step.key} className="flex flex-1 items-center">
              <div className="flex items-center gap-2">
                <div
                  className={`flex h-7 w-7 shrink-0 items-center justify-center rounded-full border-2 text-xs font-semibold ${circleCls}`}
                >
                  {isHold ? (
                    <AlertTriangle className="h-3.5 w-3.5" />
                  ) : isRejected ? (
                    <XCircle className="h-3.5 w-3.5" />
                  ) : isCompleted ? (
                    <Check className="h-3.5 w-3.5" />
                  ) : (
                    idx + 1
                  )}
                </div>
                <span
                  className={`hidden text-xs font-semibold sm:inline ${
                    isHold
                      ? 'text-amber-800'
                      : isRejected
                        ? 'text-rose-700'
                        : isCompleted || isCurrent
                          ? 'text-slate-900'
                          : 'text-slate-400'
                  }`}
                >
                  {labelText}
                </span>
              </div>
              {idx < STEPS.length - 1 && (
                <div
                  className={`mx-2 h-0.5 flex-1 ${
                    idx < activeIndex ? 'bg-emerald-500' : 'bg-slate-200'
                  }`}
                />
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
