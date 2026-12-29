import {
  Activity,
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  ClipboardCheck,
  Copy,
  ExternalLink,
  Flame,
  Info,
  Lock,
  Printer,
  QrCode,
  ShieldAlert,
  Upload,
  XCircle,
  Zap,
} from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import React, { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  batchApi,
  extractApiError,
  formatDateTime,
  formatNum,
  haccpApi,
  kineticsApi,
} from '../api/client';
import { BatchStepper } from '../components/BatchStepper';
import { KineticsChart } from '../components/KineticsChart';
import { PrintableCertificate } from '../components/PrintableCertificate';
import { CaStatusBadge, StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import type { BatchDetail, ParsedApiError, PresetDatasetInfo } from '../types/api';

export function BatchDetailPage() {
  const { id } = useParams<{ id: string }>();
  const batchId = Number(id);
  const { isAdmin } = useAuth();

  const [batch, setBatch] = useState<BatchDetail | null>(null);
  const [presets, setPresets] = useState<PresetDatasetInfo[]>([]);
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState<ParsedApiError | null>(null);
  const [actionNotice, setActionNotice] = useState<{
    type: 'success' | 'warning' | 'error';
    text: string;
    cid?: string | null;
  } | null>(null);

  // Kinetics form
  const [inputMode, setInputMode] = useState<'preset' | 'csv'>('preset');
  const [selectedPreset, setSelectedPreset] = useState('ginger');
  const [csvFile, setCsvFile] = useState<File | null>(null);
  const [targetMr, setTargetMr] = useState('0.10');
  const [fitting, setFitting] = useState(false);

  // Status transition
  const [updatingStatus, setUpdatingStatus] = useState(false);

  // CCP Check form
  const [measuredAw, setMeasuredAw] = useState('');
  const [measuredTempC, setMeasuredTempC] = useState('');
  const [submittingCcp, setSubmittingCcp] = useState(false);

  // Corrective Action form
  const [actionTaken, setActionTaken] = useState('');
  const [retestAw, setRetestAw] = useState('');
  const [submittingCa, setSubmittingCa] = useState(false);

  // Admin approval
  const [approving, setApproving] = useState(false);

  // Copy feedback
  const [copied, setCopied] = useState(false);

  const loadData = useCallback(async () => {
    if (!Number.isFinite(batchId) || batchId <= 0) {
      setPageError({
        status: 400,
        errorCode: 'INVALID_ID',
        message: 'Invalid batch ID in URL.',
        fieldErrors: null,
        correlationId: null,
      });
      setLoading(false);
      return;
    }

    setLoading(true);
    setPageError(null);
    try {
      const [detail, presetList] = await Promise.all([
        batchApi.getDetail(batchId),
        kineticsApi.listPresets().catch(() => [] as PresetDatasetInfo[]),
      ]);
      setBatch(detail);
      setPresets(presetList);
      if (presetList.length > 0 && !presetList.some((p) => p.key === selectedPreset)) {
        setSelectedPreset(presetList[0].key);
      }
    } catch (err) {
      setPageError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [batchId, selectedPreset]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const showError = (err: unknown) => {
    const parsed = extractApiError(err);
    setActionNotice({
      type: parsed.status === 503 ? 'warning' : 'error',
      text: parsed.status === 503
        ? `Scientific ML Engine Unavailable (${parsed.errorCode}): ${parsed.message} Core HACCP workflows remain available.`
        : `${parsed.message} (${parsed.errorCode})`,
      cid: parsed.correlationId,
    });
  };

  const handleAdvanceStatus = async (target: 'DRYING' | 'QA_CHECK') => {
    if (!batch) return;
    setActionNotice(null);
    setUpdatingStatus(true);
    try {
      await batchApi.updateStatus(batch.id, target);
      setActionNotice({
        type: 'success',
        text: `Batch transitioned to ${target}.`,
      });
      await loadData();
    } catch (err) {
      showError(err);
    } finally {
      setUpdatingStatus(false);
    }
  };

  const handleFitKinetics = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!batch) return;
    setActionNotice(null);

    if (inputMode === 'csv' && !csvFile) {
      setActionNotice({ type: 'error', text: 'Please select a CSV file to upload.' });
      return;
    }

    setFitting(true);
    try {
      const run = await kineticsApi.fit(batch.id, {
        preset: inputMode === 'preset' ? selectedPreset : undefined,
        file: inputMode === 'csv' && csvFile ? csvFile : undefined,
        targetMr: Number(targetMr),
      });
      setActionNotice({
        type: 'success',
        text: `Fitted ${run.bestModel} (R² = ${formatNum(run.r2, 4)}, RMSE = ${formatNum(run.rmse, 4)}, Est. LKR ${formatNum(run.estCostLkr, 2)}).`,
      });
      await loadData();
    } catch (err) {
      showError(err);
    } finally {
      setFitting(false);
    }
  };

  const handleCcpCheck = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!batch) return;
    setActionNotice(null);
    setSubmittingCcp(true);
    try {
      const result = await haccpApi.recordCcpCheck(batch.id, {
        measuredAw: Number(measuredAw),
        measuredTempC: measuredTempC.trim() ? Number(measuredTempC) : undefined,
      });
      if (result.isCompliant) {
        setActionNotice({
          type: 'success',
          text: `CCP check compliant (aw ${formatNum(result.measuredAw, 4)} <= ${formatNum(result.limitAw, 4)}). Batch RELEASED (PASSED).`,
        });
      } else {
        setActionNotice({
          type: 'warning',
          text: `CCP breach detected (aw ${formatNum(result.measuredAw, 4)} > ${formatNum(result.limitAw, 4)}). Batch automatically placed on HOLD.`,
        });
      }
      setMeasuredAw('');
      setMeasuredTempC('');
      await loadData();
    } catch (err) {
      showError(err);
    } finally {
      setSubmittingCcp(false);
    }
  };

  const handleSubmitCa = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!batch) return;
    setActionNotice(null);
    setSubmittingCa(true);
    try {
      await haccpApi.submitCorrectiveAction(batch.id, {
        actionTaken: actionTaken.trim(),
        retestAw: retestAw.trim() ? Number(retestAw) : undefined,
      });
      setActionNotice({
        type: 'success',
        text: 'Corrective action submitted. Waiting for OWNER_ADMIN review and disposition.',
      });
      setActionTaken('');
      setRetestAw('');
      await loadData();
    } catch (err) {
      showError(err);
    } finally {
      setSubmittingCa(false);
    }
  };

  const handleAdminDecision = async (decision: 'PASSED' | 'REJECTED') => {
    if (!batch) return;
    setActionNotice(null);
    setApproving(true);
    try {
      await haccpApi.approve(batch.id, { decision });
      setActionNotice({
        type: decision === 'PASSED' ? 'success' : 'warning',
        text: `Admin disposition saved: batch moved to ${decision}.`,
      });
      await loadData();
    } catch (err) {
      showError(err);
    } finally {
      setApproving(false);
    }
  };

  if (loading) {
    return (
      <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center text-sm text-slate-500">
        Loading batch hub...
      </div>
    );
  }

  if (pageError || !batch) {
    return (
      <div className="rounded-2xl border border-rose-200 bg-rose-50 p-8 text-center">
        <p className="text-sm font-semibold text-rose-800">
          {pageError?.message || 'Batch not found.'}
        </p>
        <Link
          to="/"
          className="mt-4 inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-4 py-2 text-xs font-semibold text-white"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Dashboard
        </Link>
      </div>
    );
  }

  const publicUrl = `${window.location.origin}/trace/${batch.qrToken}`;
  const isTerminal = batch.status === 'PASSED' || batch.status === 'REJECTED';
  const latestRun = batch.kineticsRuns[0] ?? null;
  const activePresetInfo = presets.find((p) => p.key === selectedPreset);
  const hasSubmittedCa = batch.correctiveActions.some((c) => c.status === 'SUBMITTED');
  const tempCapPreview = Math.min(
    Number(batch.machine.maxTempC),
    Number(batch.foodProfile.maxSafeTempC),
  );
  const retestValue = retestAw.trim() ? Number(retestAw) : null;
  const targetLimit = Number(batch.foodProfile.targetAwMax);

  const handleCopyUrl = async () => {
    try {
      await navigator.clipboard.writeText(publicUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      // Fallback ignored cleanly
    }
  };

  return (
    <>
      {/* Screen Interactive UI (hidden on print) */}
      <div className="space-y-6 print:hidden">
        {/* Top Back Link */}
        <div className="flex flex-wrap items-center justify-between gap-3">
          <Link
            to="/"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900"
          >
            <ArrowLeft className="h-4 w-4" />
            All Batches
          </Link>
          <div className="flex flex-wrap items-center gap-2">
            {batch.status === 'PLANNED' && (
              <button
                type="button"
                disabled={updatingStatus}
                onClick={() => handleAdvanceStatus('DRYING')}
                className="inline-flex items-center gap-1.5 rounded-lg bg-sky-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-sky-700 disabled:opacity-60"
              >
                <Flame className="h-4 w-4" />
                Start Drying Cycle
              </button>
            )}
            {batch.status === 'DRYING' && (
              <button
                type="button"
                disabled={updatingStatus}
                onClick={() => handleAdvanceStatus('QA_CHECK')}
                className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
              >
                <ClipboardCheck className="h-4 w-4" />
                Move to QA Check (aw)
              </button>
            )}
            <button
              type="button"
              onClick={() => window.print()}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Printer className="h-4 w-4" />
              Print / Save PDF Certificate
            </button>
          </div>
        </div>

        {/* Batch Header & Stepper */}
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div>
              <div className="flex flex-wrap items-center gap-2.5">
                <h1 className="font-mono text-2xl font-bold text-slate-900">{batch.batchCode}</h1>
                <StatusBadge status={batch.status} />
              </div>
              <div className="mt-2 flex flex-wrap gap-2 text-xs text-slate-600">
                <span className="rounded-md bg-slate-100 px-2.5 py-1 font-medium">
                  {batch.foodProfile.name} ({batch.foodProfile.category})
                </span>
                <span className="rounded-md bg-slate-100 px-2.5 py-1 font-medium">
                  {batch.machine.name} ({formatNum(batch.machine.ratedPowerKw, 1)} kW)
                </span>
                <span className="rounded-md bg-slate-100 px-2.5 py-1 font-medium">
                  {formatNum(batch.batchWeightKg, 1)} kg
                </span>
                <span className="rounded-md bg-emerald-50 px-2.5 py-1 font-semibold text-emerald-800">
                  CCP Limit: aw &le; {formatNum(batch.foodProfile.targetAwMax, 4)}
                </span>
                <span className="rounded-md bg-teal-50 px-2.5 py-1 font-semibold text-teal-800">
                  T_cap = {formatNum(tempCapPreview, 1)} °C
                </span>
              </div>
            </div>
            <div className="text-right text-xs text-slate-500">
              <div>Created by {batch.createdByEmail}</div>
              <div>{formatDateTime(batch.createdAt)}</div>
            </div>
          </div>

          <div className="mt-6 border-t border-slate-100 pt-5">
            <BatchStepper status={batch.status} />
          </div>
        </div>

        {/* Action Feedback Banner */}
        {actionNotice && (
          <div
            className={`rounded-xl border p-3.5 text-sm ${
              actionNotice.type === 'success'
                ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                : actionNotice.type === 'warning'
                  ? 'border-amber-300 bg-amber-50 text-amber-900'
                  : 'border-rose-200 bg-rose-50 text-rose-900'
            }`}
          >
            <div className="font-medium">{actionNotice.text}</div>
            {actionNotice.cid && (
              <div className="mt-1 font-mono text-[11px] opacity-80">cid: {actionNotice.cid}</div>
            )}
          </div>
        )}

        {/* ========================= */}
        {/* DRYING KINETICS OPTIMIZER */}
        {/* ========================= */}
        <section className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Activity className="h-5 w-5 text-teal-600" />
              <div>
                <h2 className="text-lg font-bold text-slate-900">
                  Drying Kinetics &amp; 3-Stage Schedule Optimizer
                </h2>
                <p className="text-xs text-slate-500">
                  FastAPI + SciPy nonlinear curve fitting (Newton, Page, Henderson–Pabis, Modified Page)
                </p>
              </div>
            </div>
            {isTerminal && (
              <span className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-600">
                <Lock className="h-3.5 w-3.5" />
                Locked (Terminal Batch)
              </span>
            )}
          </div>

          {!isTerminal && (
            <form
              onSubmit={handleFitKinetics}
              className="rounded-xl border border-slate-200 bg-slate-50 p-4"
            >
              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={() => setInputMode('preset')}
                  className={`rounded-lg px-3 py-1.5 text-xs font-semibold ${
                    inputMode === 'preset'
                      ? 'bg-teal-600 text-white'
                      : 'border border-slate-300 bg-white text-slate-700'
                  }`}
                >
                  Preset Scientific Dataset
                </button>
                <button
                  type="button"
                  onClick={() => setInputMode('csv')}
                  className={`inline-flex items-center gap-1 rounded-lg px-3 py-1.5 text-xs font-semibold ${
                    inputMode === 'csv'
                      ? 'bg-teal-600 text-white'
                      : 'border border-slate-300 bg-white text-slate-700'
                  }`}
                >
                  <Upload className="h-3.5 w-3.5" />
                  Upload CSV
                </button>
              </div>

              <div className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-12">
                <div className="md:col-span-7">
                  {inputMode === 'preset' ? (
                    <div>
                      <label className="block text-xs font-semibold text-slate-700">
                        Select Commodity Dataset
                      </label>
                      <select
                        value={selectedPreset}
                        onChange={(e) => setSelectedPreset(e.target.value)}
                        className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                      >
                        {presets.map((p) => (
                          <option key={p.key} value={p.key}>
                            {p.label} — DOI: {p.referenceDoi}
                          </option>
                        ))}
                      </select>
                      {activePresetInfo && (
                        <div className="mt-2 flex flex-wrap items-center gap-2 text-[11px] text-slate-600">
                          <span className="rounded bg-amber-100 px-2 py-0.5 font-bold text-amber-900">
                            SYNTHETIC_CALIBRATED_DEMO
                          </span>
                          <span>Ref DOI: {activePresetInfo.referenceDoi}</span>
                        </div>
                      )}
                    </div>
                  ) : (
                    <div>
                      <label className="block text-xs font-semibold text-slate-700">
                        CSV File (columns: time_min, moisture_ratio or weight_g, temp_c?)
                      </label>
                      <input
                        type="file"
                        accept=".csv,text/csv"
                        onChange={(e) => setCsvFile(e.target.files?.[0] ?? null)}
                        className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs"
                      />
                    </div>
                  )}
                </div>

                <div className="md:col-span-2">
                  <label className="block text-xs font-semibold text-slate-700">Target MR</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.02"
                    max="0.90"
                    value={targetMr}
                    onChange={(e) => setTargetMr(e.target.value)}
                    className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                  />
                </div>

                <div className="flex items-end md:col-span-3">
                  <button
                    type="submit"
                    disabled={fitting}
                    className="flex w-full items-center justify-center gap-2 rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-700 disabled:opacity-60"
                  >
                    <Activity className="h-4 w-4" />
                    {fitting ? 'Fitting Curve...' : 'Run Kinetics Fit'}
                  </button>
                </div>
              </div>
            </form>
          )}

          {latestRun ? (
            <div className="space-y-5">
              {/* Metrics KPI Strip */}
              <div className="grid grid-cols-2 gap-3 lg:grid-cols-5">
                <div className="rounded-xl border border-teal-200 bg-teal-50/70 p-3.5">
                  <div className="text-[11px] font-semibold uppercase text-teal-700">Best Model</div>
                  <div className="mt-1 text-lg font-bold text-teal-950">{latestRun.bestModel}</div>
                  <div className="text-[11px] text-teal-700">
                    MR: {latestRun.params?.moistureRatioSource ?? 'PROVIDED'}
                  </div>
                </div>
                <div className="rounded-xl border border-slate-200 p-3.5">
                  <div className="text-[11px] font-semibold uppercase text-slate-500">R²</div>
                  <div className="mt-1 text-lg font-bold text-slate-900">
                    {formatNum(latestRun.r2, 4)}
                  </div>
                </div>
                <div className="rounded-xl border border-slate-200 p-3.5">
                  <div className="text-[11px] font-semibold uppercase text-slate-500">RMSE</div>
                  <div className="mt-1 text-lg font-bold text-slate-900">
                    {formatNum(latestRun.rmse, 4)}
                  </div>
                </div>
                <div className="rounded-xl border border-slate-200 p-3.5">
                  <div className="text-[11px] font-semibold uppercase text-slate-500">MAE</div>
                  <div className="mt-1 text-lg font-bold text-slate-900">
                    {formatNum(latestRun.mae, 4)}
                  </div>
                </div>
                <div className="rounded-xl border border-amber-200 bg-amber-50/60 p-3.5">
                  <div className="flex items-center gap-1 text-[11px] font-semibold uppercase text-amber-800">
                    <Zap className="h-3.5 w-3.5" />
                    Est. Electricity
                  </div>
                  <div className="mt-1 text-lg font-bold text-amber-950">
                    LKR {formatNum(latestRun.estCostLkr, 2)}
                  </div>
                  <div className="text-[11px] text-amber-800">
                    {formatNum(latestRun.schedule?.totalHours, 2)} hrs @{' '}
                    {formatNum(batch.machine.ratedPowerKw, 1)} kW
                  </div>
                </div>
              </div>

              {/* Recharts Drying Curve & Residual Plot */}
              <KineticsChart run={latestRun} />

              {/* 3-Stage Machine Schedule */}
              <div>
                <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
                  <h3 className="text-sm font-bold text-slate-900">
                    Recommended 3-Stage Machine Drying Schedule
                  </h3>
                  <span className="rounded-full bg-teal-50 px-2.5 py-0.5 text-xs font-semibold text-teal-800">
                    Total: {formatNum(latestRun.schedule?.totalDurationMin, 1)} min · T_cap ≤{' '}
                    {formatNum(latestRun.schedule?.tempCapC, 1)} °C
                  </span>
                </div>
                <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
                  {(latestRun.schedule?.stages ?? []).map((stage) => (
                    <div
                      key={stage.stageNumber}
                      className="rounded-xl border border-slate-200 bg-slate-50 p-4"
                    >
                      <div className="flex items-center justify-between">
                        <span className="text-[11px] font-bold uppercase tracking-wide text-teal-700">
                          Stage {stage.stageNumber}
                        </span>
                        <span className="rounded-full bg-white px-2 py-0.5 text-xs font-semibold text-slate-700 ring-1 ring-slate-200">
                          {formatNum(stage.durationMin, 1)} min
                        </span>
                      </div>
                      <div className="mt-1 text-sm font-bold text-slate-900">{stage.stageName}</div>
                      <div className="mt-1 text-xl font-bold text-teal-700">
                        {formatNum(stage.targetTempC, 1)} °C
                      </div>
                      <p className="mt-1.5 text-xs text-slate-600">{stage.purpose}</p>
                    </div>
                  ))}
                </div>
              </div>

              {/* All-4-Model Comparison Table */}
              <div>
                <h3 className="mb-2 text-sm font-bold text-slate-900">
                  Thin-Layer Model Comparison
                </h3>
                <div className="overflow-x-auto rounded-xl border border-slate-200">
                  <table className="w-full min-w-[540px] text-left text-xs">
                    <thead className="bg-slate-50 font-semibold uppercase text-slate-500">
                      <tr>
                        <th className="px-3 py-2.5">Model</th>
                        <th className="px-3 py-2.5">Status</th>
                        <th className="px-3 py-2.5">Parameters</th>
                        <th className="px-3 py-2.5">R²</th>
                        <th className="px-3 py-2.5">RMSE</th>
                        <th className="px-3 py-2.5">MAE</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {(latestRun.params?.models ?? []).map((m) => {
                        const isBest = m.modelName === latestRun.bestModel;
                        return (
                          <tr
                            key={m.modelName}
                            className={isBest ? 'bg-teal-50/60 font-semibold' : ''}
                          >
                            <td className="px-3 py-2 text-slate-900">
                              {m.modelName}
                              {isBest && (
                                <span className="ml-2 rounded-full bg-teal-600 px-2 py-0.5 text-[10px] font-bold text-white">
                                  BEST
                                </span>
                              )}
                            </td>
                            <td className="px-3 py-2">
                              {m.converged ? (
                                <span className="text-emerald-700">Converged</span>
                              ) : (
                                <span className="text-rose-600">Failed</span>
                              )}
                            </td>
                            <td className="px-3 py-2 font-mono text-[11px] text-slate-700">
                              {m.converged
                                ? Object.entries(m.parameters)
                                    .map(([k, v]) => `${k}=${Number(v).toFixed(4)}`)
                                    .join(', ')
                                : m.errorMessage ?? '—'}
                            </td>
                            <td className="px-3 py-2">{formatNum(m.r2, 4)}</td>
                            <td className="px-3 py-2">{formatNum(m.rmse, 4)}</td>
                            <td className="px-3 py-2">{formatNum(m.mae, 4)}</td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              </div>

              {/* Scientific Disclaimer */}
              <div className="flex items-start gap-2.5 rounded-xl border border-amber-200 bg-amber-50 p-3.5 text-xs text-amber-900">
                <Info className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
                <div>
                  <strong>Scientific Transparency Notice: </strong>
                  {latestRun.schedule?.disclaimer ??
                    'Moisture Ratio (MR) curve-fit schedules and LKR electricity estimates are approximations only. Final release requires direct Water Activity (aw) CCP verification.'}
                </div>
              </div>
            </div>
          ) : (
            <div className="rounded-xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500">
              No drying kinetics run recorded yet. Select a preset dataset or upload a CSV above to
              generate curve-fit metrics, residual plot, and a 3-stage drying schedule.
            </div>
          )}
        </section>

        {/* ========================= */}
        {/* HACCP & QR TWO-COL GRID   */}
        {/* ========================= */}
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          {/* Left 2 Columns: HACCP Controls & History */}
          <div className="space-y-6 lg:col-span-2">
            {/* CCP Water Activity Check Form */}
            {batch.status === 'QA_CHECK' && (
              <section className="rounded-2xl border border-indigo-200 bg-white p-6 shadow-sm">
                <h2 className="text-base font-bold text-slate-900">
                  Critical Control Point (CCP) — Water Activity Check
                </h2>
                <p className="mt-1 text-xs text-slate-600">
                  Critical Limit: <strong>aw &le; {formatNum(batch.foodProfile.targetAwMax, 4)}</strong>.
                  Entering a reading above this limit automatically transitions the batch to{' '}
                  <strong className="text-amber-800">HOLD</strong>.
                </p>
                <form onSubmit={handleCcpCheck} className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700">
                      Measured aw (0–1)
                    </label>
                    <input
                      type="number"
                      step="0.001"
                      min="0.01"
                      max="0.999"
                      required
                      value={measuredAw}
                      onChange={(e) => setMeasuredAw(e.target.value)}
                      placeholder="0.58"
                      className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700">
                      Product Temp (°C, opt.)
                    </label>
                    <input
                      type="number"
                      step="0.1"
                      value={measuredTempC}
                      onChange={(e) => setMeasuredTempC(e.target.value)}
                      placeholder="55.0"
                      className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    />
                  </div>
                  <div className="flex items-end">
                    <button
                      type="submit"
                      disabled={submittingCcp}
                      className="w-full rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
                    >
                      {submittingCcp ? 'Recording...' : 'Submit CCP Check'}
                    </button>
                  </div>
                </form>
              </section>
            )}

            {/* HOLD: Corrective Action & Admin Approval */}
            {batch.status === 'HOLD' && (
              <section className="space-y-4 rounded-2xl border border-amber-300 bg-amber-50/40 p-6 shadow-sm">
                <div className="flex items-start gap-2.5">
                  <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
                  <div>
                    <h2 className="text-base font-bold text-amber-950">
                      Batch on HOLD — Corrective Action Required
                    </h2>
                    <p className="text-xs text-amber-800">
                      Submit the remediation performed and re-test aw. Only{' '}
                      <strong>OWNER_ADMIN</strong> can approve release (PASSED) or reject.
                    </p>
                  </div>
                </div>

                <form onSubmit={handleSubmitCa} className="space-y-3 rounded-xl bg-white p-4 border border-amber-200">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700">
                      Corrective Action Taken
                    </label>
                    <textarea
                      required
                      rows={2}
                      value={actionTaken}
                      onChange={(e) => setActionTaken(e.target.value)}
                      placeholder="e.g., Extended Stage 3 finish drying for 45 mins at 55°C and re-measured aw."
                      className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    />
                  </div>
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700">
                        Re-test Water Activity (retestAw)
                      </label>
                      <input
                        type="number"
                        step="0.001"
                        min="0.01"
                        max="0.999"
                        value={retestAw}
                        onChange={(e) => setRetestAw(e.target.value)}
                        placeholder="0.56"
                        className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                      />
                      {retestValue !== null && !Number.isNaN(retestValue) && (
                        <p
                          className={`mt-1 text-xs font-semibold ${
                            retestValue <= targetLimit ? 'text-emerald-700' : 'text-rose-700'
                          }`}
                        >
                          {retestValue <= targetLimit
                            ? `Compliant (≤ ${formatNum(targetLimit, 4)})`
                            : `Still above limit (> ${formatNum(targetLimit, 4)})`}
                        </p>
                      )}
                    </div>
                    <div className="flex items-end">
                      <button
                        type="submit"
                        disabled={submittingCa}
                        className="w-full rounded-lg bg-amber-600 px-4 py-2 text-sm font-semibold text-white hover:bg-amber-700 disabled:opacity-60"
                      >
                        {submittingCa ? 'Submitting...' : 'Submit Corrective Action'}
                      </button>
                    </div>
                  </div>
                </form>

                {/* Admin Approval Gate */}
                <div className="rounded-xl border border-slate-200 bg-white p-4">
                  <h3 className="text-sm font-bold text-slate-900">
                    OWNER_ADMIN Disposition Gate
                  </h3>
                  {isAdmin ? (
                    <div className="mt-3 flex flex-wrap items-center gap-3">
                      <button
                        type="button"
                        disabled={approving || !hasSubmittedCa}
                        onClick={() => handleAdminDecision('PASSED')}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
                      >
                        <CheckCircle2 className="h-4 w-4" />
                        Approve → PASSED
                      </button>
                      <button
                        type="button"
                        disabled={approving || !hasSubmittedCa}
                        onClick={() => handleAdminDecision('REJECTED')}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-rose-600 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-700 disabled:opacity-50"
                      >
                        <XCircle className="h-4 w-4" />
                        Reject → REJECTED
                      </button>
                      {!hasSubmittedCa && (
                        <span className="text-xs text-slate-500">
                          Submit a corrective action first to unlock disposition.
                        </span>
                      )}
                    </div>
                  ) : (
                    <div className="mt-2 flex items-center gap-2 rounded-lg bg-slate-50 p-3 text-xs text-slate-600">
                      <ShieldAlert className="h-4 w-4 shrink-0 text-amber-600" />
                      Locked: OPERATOR role cannot approve or reject a HOLD batch (backend returns
                      403 Forbidden). Ask an OWNER_ADMIN to review.
                    </div>
                  )}
                </div>
              </section>
            )}

            {/* CCP History Table */}
            <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="text-sm font-bold text-slate-900">CCP Water Activity Log History</h3>
              <div className="mt-3 overflow-x-auto">
                <table className="w-full min-w-[480px] text-left text-xs">
                  <thead className="border-b border-slate-200 text-slate-500">
                    <tr>
                      <th className="py-2 pr-3">Measured aw</th>
                      <th className="py-2 pr-3">Limit aw</th>
                      <th className="py-2 pr-3">Temp</th>
                      <th className="py-2 pr-3">Result</th>
                      <th className="py-2 pr-3">Recorded By</th>
                      <th className="py-2">Time</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {batch.ccpLogs.length === 0 ? (
                      <tr>
                        <td colSpan={6} className="py-4 text-center text-slate-400">
                          No CCP checks logged yet.
                        </td>
                      </tr>
                    ) : (
                      batch.ccpLogs.map((log) => (
                        <tr key={log.id}>
                          <td className="py-2 pr-3 font-bold text-slate-900">
                            {formatNum(log.measuredAw, 4)}
                          </td>
                          <td className="py-2 pr-3">{formatNum(log.limitAw, 4)}</td>
                          <td className="py-2 pr-3">
                            {log.measuredTempC !== null ? `${formatNum(log.measuredTempC, 1)} °C` : '—'}
                          </td>
                          <td className="py-2 pr-3">
                            <span
                              className={`rounded-full px-2 py-0.5 font-semibold ${
                                log.isCompliant
                                  ? 'bg-emerald-50 text-emerald-700'
                                  : 'bg-amber-100 text-amber-800'
                              }`}
                            >
                              {log.isCompliant ? 'PASS' : 'BREACH (HOLD)'}
                            </span>
                          </td>
                          <td className="py-2 pr-3 text-slate-600">{log.recordedByEmail}</td>
                          <td className="py-2 text-slate-500">{formatDateTime(log.createdAt)}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </section>

            {/* Corrective Actions History */}
            <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="text-sm font-bold text-slate-900">Corrective Actions History</h3>
              <div className="mt-3 space-y-2.5">
                {batch.correctiveActions.length === 0 ? (
                  <p className="text-xs text-slate-400">No corrective actions recorded.</p>
                ) : (
                  batch.correctiveActions.map((ca) => (
                    <div
                      key={ca.id}
                      className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <CaStatusBadge status={ca.status} />
                        <span className="font-semibold text-slate-700">
                          Re-test aw: {formatNum(ca.retestAw, 4)}
                        </span>
                      </div>
                      <p className="mt-2 text-slate-800">{ca.actionTaken}</p>
                      <div className="mt-1.5 flex flex-wrap gap-x-4 text-[11px] text-slate-500">
                        <span>Submitted: {ca.submittedByEmail}</span>
                        <span>Approved by: {ca.approvedByEmail ?? 'Pending'}</span>
                        <span>{formatDateTime(ca.createdAt)}</span>
                      </div>
                    </div>
                  ))
                )}
              </div>
            </section>
          </div>

          {/* Right Column: QR Traceability & Batch Audit Timeline */}
          <div className="space-y-6">
            <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-center gap-2 text-sm font-bold text-slate-900">
                <QrCode className="h-4 w-4 text-teal-600" />
                Public QR Traceability
              </div>
              <p className="mt-1 text-xs text-slate-500">
                Privacy-safe summary page (no emails, hashes, or internal costs exposed).
              </p>
              <div className="mt-4 flex justify-center rounded-xl border border-slate-200 bg-slate-50 p-4">
                <QRCodeSVG value={publicUrl} size={148} />
              </div>
              <div className="mt-3 truncate rounded-lg bg-slate-100 px-2.5 py-1.5 font-mono text-[11px] text-slate-600">
                /trace/{batch.qrToken}
              </div>
              <div className="mt-3 grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={handleCopyUrl}
                  className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                >
                  <Copy className="h-3.5 w-3.5" />
                  {copied ? 'Copied!' : 'Copy Link'}
                </button>
                <a
                  href={publicUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-teal-600 px-3 py-2 text-xs font-semibold text-white hover:bg-teal-700"
                >
                  <ExternalLink className="h-3.5 w-3.5" />
                  Open Trace
                </a>
              </div>
            </section>

            {/* Compact Audit Events Timeline */}
            <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="text-sm font-bold text-slate-900">Batch Audit Trail</h3>
              <p className="text-[11px] text-slate-500">Append-only immutable events</p>
              <div className="mt-3 max-h-96 space-y-2.5 overflow-y-auto pr-1">
                {batch.auditEvents.map((ev) => (
                  <div key={ev.id} className="rounded-lg border border-slate-100 bg-slate-50 p-2.5 text-xs">
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-mono text-[10px] font-bold text-teal-700">
                        {ev.eventType}
                      </span>
                      <span className="text-[10px] text-slate-400">
                        {formatDateTime(ev.createdAt)}
                      </span>
                    </div>
                    <p className="mt-1 text-[11px] text-slate-700">{ev.summary}</p>
                    <div className="mt-1 text-[10px] text-slate-400">
                      {ev.actorEmail} ({ev.actorRole})
                    </div>
                  </div>
                ))}
              </div>
            </section>
          </div>
        </div>
      </div>

      {/* Print-Only A4 Compliance Certificate */}
      <PrintableCertificate batch={batch} publicUrl={publicUrl} />
    </>
  );
}
