import { QRCodeSVG } from 'qrcode.react';
import { formatDateTime, formatNum } from '../api/client';
import type { BatchDetail } from '../types/api';

interface PrintableCertificateProps {
  batch: BatchDetail;
  publicUrl: string;
}

export function PrintableCertificate({ batch, publicUrl }: PrintableCertificateProps) {
  const latestRun = batch.kineticsRuns[0] ?? null;
  const stages = latestRun?.schedule?.stages ?? [];

  return (
    <section className="hidden print:block bg-white text-slate-900">
      <div className="border-b-2 border-slate-900 pb-4 flex items-start justify-between">
        <div>
          <p className="text-xs font-bold uppercase tracking-widest text-teal-700">
            DehydraTwin — Mechanical Food Dehydration Platform
          </p>
          <h1 className="mt-1 text-2xl font-bold text-slate-900">
            HACCP Batch Compliance &amp; Traceability Certificate
          </h1>
          <p className="mt-1 text-xs text-slate-600">
            Batch Code: <span className="font-mono font-semibold">{batch.batchCode}</span> ·
            Generated: {new Date().toLocaleString('en-GB')}
          </p>
        </div>
        <div className="text-right">
          <div className="inline-block rounded-lg border-2 border-slate-900 px-3 py-1 text-sm font-bold uppercase tracking-wide">
            STATUS: {batch.status}
          </div>
          <div className="mt-2 flex justify-end">
            <QRCodeSVG value={publicUrl} size={76} />
          </div>
        </div>
      </div>

      {/* Batch Metadata */}
      <div className="mt-5 grid grid-cols-2 gap-4 text-xs">
        <div className="rounded-lg border border-slate-300 p-3">
          <h2 className="font-bold uppercase tracking-wide text-slate-600">Batch Information</h2>
          <dl className="mt-2 space-y-1">
            <div className="flex justify-between">
              <dt className="text-slate-500">Commodity:</dt>
              <dd className="font-semibold">{batch.foodProfile.name}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-500">Category:</dt>
              <dd>{batch.foodProfile.category}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-500">Batch Weight:</dt>
              <dd>{formatNum(batch.batchWeightKg, 2)} kg</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-500">Target aw Limit:</dt>
              <dd className="font-semibold">&le; {formatNum(batch.foodProfile.targetAwMax, 4)}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-500">Created At:</dt>
              <dd>{formatDateTime(batch.createdAt)}</dd>
            </div>
          </dl>
        </div>

        <div className="rounded-lg border border-slate-300 p-3">
          <h2 className="font-bold uppercase tracking-wide text-slate-600">Mechanical Dryer</h2>
          <dl className="mt-2 space-y-1">
            <div className="flex justify-between">
              <dt className="text-slate-500">Machine Name:</dt>
              <dd className="font-semibold">{batch.machine.name}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-500">Dryer Type:</dt>
              <dd>{batch.machine.dryerType}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-500">Tray Count:</dt>
              <dd>{batch.machine.trayCount}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-500">Rated Power:</dt>
              <dd>{formatNum(batch.machine.ratedPowerKw, 2)} kW</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-500">Max Temp (Machine / Food):</dt>
              <dd>
                {formatNum(batch.machine.maxTempC, 1)} °C / {formatNum(batch.foodProfile.maxSafeTempC, 1)} °C
              </dd>
            </div>
          </dl>
        </div>
      </div>

      {/* Drying Kinetics Summary */}
      {latestRun && (
        <div className="mt-5 rounded-lg border border-slate-300 p-3 text-xs">
          <div className="flex items-center justify-between">
            <h2 className="font-bold uppercase tracking-wide text-slate-600">
              Latest Drying Kinetics Optimization
            </h2>
            <span className="font-semibold">
              Model: {latestRun.bestModel} · R²={formatNum(latestRun.r2, 4)} · RMSE=
              {formatNum(latestRun.rmse, 4)} · Est. Cost: LKR {formatNum(latestRun.estCostLkr, 2)}
            </span>
          </div>
          {stages.length > 0 && (
            <table className="mt-2 w-full border-collapse border border-slate-300 text-left">
              <thead>
                <tr className="bg-slate-100">
                  <th className="border border-slate-300 px-2 py-1">Stage</th>
                  <th className="border border-slate-300 px-2 py-1">Phase</th>
                  <th className="border border-slate-300 px-2 py-1">Duration (min)</th>
                  <th className="border border-slate-300 px-2 py-1">Target Temp (°C)</th>
                </tr>
              </thead>
              <tbody>
                {stages.map((s) => (
                  <tr key={s.stageNumber}>
                    <td className="border border-slate-300 px-2 py-1">{s.stageNumber}</td>
                    <td className="border border-slate-300 px-2 py-1">{s.stageName}</td>
                    <td className="border border-slate-300 px-2 py-1">{formatNum(s.durationMin, 1)}</td>
                    <td className="border border-slate-300 px-2 py-1">{formatNum(s.targetTempC, 1)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      {/* CCP Logs */}
      <div className="mt-5 text-xs">
        <h2 className="font-bold uppercase tracking-wide text-slate-600">
          Critical Control Point (CCP) Water Activity Logs
        </h2>
        <table className="mt-2 w-full border-collapse border border-slate-300 text-left">
          <thead>
            <tr className="bg-slate-100">
              <th className="border border-slate-300 px-2 py-1">Time</th>
              <th className="border border-slate-300 px-2 py-1">Measured aw</th>
              <th className="border border-slate-300 px-2 py-1">Limit aw</th>
              <th className="border border-slate-300 px-2 py-1">Temp (°C)</th>
              <th className="border border-slate-300 px-2 py-1">Compliant</th>
              <th className="border border-slate-300 px-2 py-1">Recorded By</th>
            </tr>
          </thead>
          <tbody>
            {batch.ccpLogs.length === 0 ? (
              <tr>
                <td colSpan={6} className="border border-slate-300 px-2 py-2 text-center text-slate-500">
                  No CCP checks recorded yet.
                </td>
              </tr>
            ) : (
              batch.ccpLogs.map((log) => (
                <tr key={log.id}>
                  <td className="border border-slate-300 px-2 py-1">{formatDateTime(log.createdAt)}</td>
                  <td className="border border-slate-300 px-2 py-1 font-semibold">
                    {formatNum(log.measuredAw, 4)}
                  </td>
                  <td className="border border-slate-300 px-2 py-1">{formatNum(log.limitAw, 4)}</td>
                  <td className="border border-slate-300 px-2 py-1">
                    {formatNum(log.measuredTempC, 1)}
                  </td>
                  <td className="border border-slate-300 px-2 py-1 font-semibold">
                    {log.isCompliant ? 'YES' : 'NO (AUTO-HOLD)'}
                  </td>
                  <td className="border border-slate-300 px-2 py-1">{log.recordedByEmail}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {/* Corrective Actions */}
      {batch.correctiveActions.length > 0 && (
        <div className="mt-5 text-xs">
          <h2 className="font-bold uppercase tracking-wide text-slate-600">
            Corrective Actions &amp; Disposition Sign-off
          </h2>
          <table className="mt-2 w-full border-collapse border border-slate-300 text-left">
            <thead>
              <tr className="bg-slate-100">
                <th className="border border-slate-300 px-2 py-1">Action Taken</th>
                <th className="border border-slate-300 px-2 py-1">Re-test aw</th>
                <th className="border border-slate-300 px-2 py-1">Status</th>
                <th className="border border-slate-300 px-2 py-1">Submitted By</th>
                <th className="border border-slate-300 px-2 py-1">Approved By</th>
              </tr>
            </thead>
            <tbody>
              {batch.correctiveActions.map((ca) => (
                <tr key={ca.id}>
                  <td className="border border-slate-300 px-2 py-1">{ca.actionTaken}</td>
                  <td className="border border-slate-300 px-2 py-1 font-semibold">
                    {formatNum(ca.retestAw, 4)}
                  </td>
                  <td className="border border-slate-300 px-2 py-1 font-semibold">{ca.status}</td>
                  <td className="border border-slate-300 px-2 py-1">{ca.submittedByEmail}</td>
                  <td className="border border-slate-300 px-2 py-1">{ca.approvedByEmail ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Disclaimer & Signatures */}
      <div className="mt-6 rounded-lg border border-slate-300 bg-slate-50 p-3 text-[11px] text-slate-600">
        <strong>Scientific &amp; Compliance Notice:</strong> Moisture Ratio (MR) curve-fit schedules and
        constant-power LKR electricity estimates are decision-support tools only. Final food safety release
        is governed strictly by verified direct Water Activity (aw) CCP measurements and OWNER_ADMIN sign-off.
        Public Trace URL: <span className="font-mono">{publicUrl}</span>
      </div>

      <div className="mt-10 grid grid-cols-2 gap-12 text-xs">
        <div>
          <div className="border-t border-slate-700 pt-1 text-slate-600">Operator Signature &amp; Date</div>
        </div>
        <div>
          <div className="border-t border-slate-700 pt-1 text-slate-600">
            OWNER_ADMIN / QA Release Signature &amp; Date
          </div>
        </div>
      </div>
    </section>
  );
}
