import {
  AlertTriangle,
  ArrowRight,
  CheckCircle2,
  Flame,
  Package,
  Plus,
  QrCode,
  X,
} from 'lucide-react';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { batchApi, extractApiError, formatDateTime, formatNum, profileApi } from '../api/client';
import { StatusBadge } from '../components/StatusBadge';
import type {
  BatchStatus,
  BatchSummary,
  FoodProfile,
  MachineProfile,
  ParsedApiError,
} from '../types/api';

const FILTER_TABS: (BatchStatus | 'ALL')[] = [
  'ALL',
  'PLANNED',
  'DRYING',
  'QA_CHECK',
  'HOLD',
  'PASSED',
  'REJECTED',
];

export function DashboardPage() {
  const navigate = useNavigate();

  const [allBatches, setAllBatches] = useState<BatchSummary[]>([]);
  const [filter, setFilter] = useState<BatchStatus | 'ALL'>('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<ParsedApiError | null>(null);

  // Modal state
  const [modalOpen, setModalOpen] = useState(false);
  const [machines, setMachines] = useState<MachineProfile[]>([]);
  const [foods, setFoods] = useState<FoodProfile[]>([]);
  const [selectedFoodId, setSelectedFoodId] = useState('');
  const [selectedMachineId, setSelectedMachineId] = useState('');
  const [batchWeightKg, setBatchWeightKg] = useState('15.0');
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState<ParsedApiError | null>(null);

  const loadBatches = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await batchApi.list('ALL');
      setAllBatches(data);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadBatches();
  }, [loadBatches]);

  const openCreateModal = async () => {
    setCreateError(null);
    setModalOpen(true);
    try {
      const [mList, fList] = await Promise.all([
        profileApi.listMachines(),
        profileApi.listFoods(),
      ]);
      setMachines(mList);
      setFoods(fList);
      if (fList.length > 0 && !selectedFoodId) setSelectedFoodId(String(fList[0].id));
      if (mList.length > 0 && !selectedMachineId) setSelectedMachineId(String(mList[0].id));
    } catch (err) {
      setCreateError(extractApiError(err));
    }
  };

  const selectedFood = foods.find((f) => String(f.id) === selectedFoodId);
  const selectedMachine = machines.find((m) => String(m.id) === selectedMachineId);
  const previewTempCap =
    selectedFood && selectedMachine
      ? Math.min(Number(selectedFood.maxSafeTempC), Number(selectedMachine.maxTempC))
      : null;

  const handleCreateBatch = async (e: React.FormEvent) => {
    e.preventDefault();
    setCreateError(null);
    setCreating(true);
    try {
      const created = await batchApi.create({
        foodProfileId: Number(selectedFoodId),
        machineId: Number(selectedMachineId),
        batchWeightKg: Number(batchWeightKg),
      });
      setModalOpen(false);
      navigate(`/batches/${created.id}`);
    } catch (err) {
      setCreateError(extractApiError(err));
    } finally {
      setCreating(false);
    }
  };

  const kpis = useMemo(() => {
    return {
      total: allBatches.length,
      drying: allBatches.filter((b) => b.status === 'DRYING').length,
      hold: allBatches.filter((b) => b.status === 'HOLD').length,
      passed: allBatches.filter((b) => b.status === 'PASSED').length,
    };
  }, [allBatches]);

  const filteredBatches = useMemo(
    () => (filter === 'ALL' ? allBatches : allBatches.filter((b) => b.status === filter)),
    [allBatches, filter],
  );

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Production Batches</h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Track mechanical dehydration cycles, thin-layer kinetics, and HACCP Water Activity checks
          </p>
        </div>
        <button
          type="button"
          onClick={openCreateModal}
          className="inline-flex items-center gap-2 rounded-lg bg-teal-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-teal-700"
        >
          <Plus className="h-4 w-4" />
          New Batch
        </button>
      </div>

      {/* KPI Strip */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>Total Batches</span>
            <Package className="h-4 w-4 text-slate-400" />
          </div>
          <div className="mt-2 text-2xl font-bold text-slate-900">{kpis.total}</div>
        </div>
        <div className="rounded-xl border border-sky-200 bg-sky-50/50 p-4 shadow-sm">
          <div className="flex items-center justify-between text-xs font-semibold text-sky-700">
            <span>Currently Drying</span>
            <Flame className="h-4 w-4 text-sky-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-sky-900">{kpis.drying}</div>
        </div>
        <div className="rounded-xl border border-amber-200 bg-amber-50/60 p-4 shadow-sm">
          <div className="flex items-center justify-between text-xs font-semibold text-amber-800">
            <span>Action Required (HOLD)</span>
            <AlertTriangle className="h-4 w-4 text-amber-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-amber-900">{kpis.hold}</div>
        </div>
        <div className="rounded-xl border border-emerald-200 bg-emerald-50/50 p-4 shadow-sm">
          <div className="flex items-center justify-between text-xs font-semibold text-emerald-700">
            <span>Released (PASSED)</span>
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-emerald-900">{kpis.passed}</div>
        </div>
      </div>

      {/* Filter Tabs */}
      <div className="flex flex-wrap gap-2">
        {FILTER_TABS.map((tab) => {
          const active = filter === tab;
          const count =
            tab === 'ALL'
              ? allBatches.length
              : allBatches.filter((b) => b.status === tab).length;
          return (
            <button
              key={tab}
              type="button"
              onClick={() => setFilter(tab)}
              className={`rounded-full px-3 py-1.5 text-xs font-semibold transition ${
                active
                  ? 'bg-slate-900 text-white'
                  : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-100'
              }`}
            >
              {tab.replace('_', ' ')} <span className="opacity-70">({count})</span>
            </button>
          );
        })}
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">
          {error.message}
        </div>
      )}

      {/* Batch Table */}
      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
        <div className="overflow-x-auto">
          <table className="w-full min-w-[780px] text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Batch Code</th>
                <th className="px-4 py-3">Commodity</th>
                <th className="px-4 py-3">Dryer</th>
                <th className="px-4 py-3">Weight</th>
                <th className="px-4 py-3">Target aw</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Created</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr>
                  <td colSpan={8} className="px-4 py-10 text-center text-sm text-slate-500">
                    Loading batches...
                  </td>
                </tr>
              ) : filteredBatches.length === 0 ? (
                <tr>
                  <td colSpan={8} className="px-4 py-12 text-center">
                    <p className="text-sm font-medium text-slate-700">No batches found for this filter.</p>
                    <button
                      type="button"
                      onClick={openCreateModal}
                      className="mt-3 inline-flex items-center gap-1.5 rounded-lg bg-teal-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-teal-700"
                    >
                      <Plus className="h-3.5 w-3.5" />
                      Create First Batch
                    </button>
                  </td>
                </tr>
              ) : (
                filteredBatches.map((batch) => (
                  <tr key={batch.id} className="transition hover:bg-slate-50/80">
                    <td className="px-4 py-3 font-mono text-xs font-semibold text-slate-900">
                      {batch.batchCode}
                    </td>
                    <td className="px-4 py-3 font-medium text-slate-800">{batch.foodName}</td>
                    <td className="px-4 py-3 text-xs text-slate-600">{batch.machineName}</td>
                    <td className="px-4 py-3 text-xs text-slate-700">
                      {formatNum(batch.batchWeightKg, 1)} kg
                    </td>
                    <td className="px-4 py-3 text-xs font-medium text-slate-700">
                      &le; {formatNum(batch.targetAwMax, 2)}
                    </td>
                    <td className="px-4 py-3">
                      <StatusBadge status={batch.status} />
                    </td>
                    <td className="px-4 py-3 text-xs text-slate-500">
                      {formatDateTime(batch.createdAt)}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center justify-end gap-2">
                        <Link
                          to={`/trace/${batch.qrToken}`}
                          target="_blank"
                          rel="noreferrer"
                          title="Open Public QR Trace Page"
                          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-100"
                        >
                          <QrCode className="h-3.5 w-3.5" />
                          QR
                        </Link>
                        <Link
                          to={`/batches/${batch.id}`}
                          className="inline-flex items-center gap-1 rounded-lg bg-teal-600 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-teal-700"
                        >
                          Open Hub
                          <ArrowRight className="h-3.5 w-3.5" />
                        </Link>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Create Batch Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-200 pb-3">
              <h2 className="text-lg font-bold text-slate-900">Create New Batch</h2>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleCreateBatch} className="mt-4 space-y-4">
              {createError && (
                <div className="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-800">
                  {createError.message}
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700">Food Profile</label>
                <select
                  required
                  value={selectedFoodId}
                  onChange={(e) => setSelectedFoodId(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-teal-500 focus:outline-none focus:ring-2 focus:ring-teal-200"
                >
                  {foods.map((food) => (
                    <option key={food.id} value={food.id}>
                      {food.name} (aw &le; {formatNum(food.targetAwMax, 2)}, max {formatNum(food.maxSafeTempC, 0)}°C)
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700">Mechanical Dryer</label>
                <select
                  required
                  value={selectedMachineId}
                  onChange={(e) => setSelectedMachineId(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-teal-500 focus:outline-none focus:ring-2 focus:ring-teal-200"
                >
                  {machines.map((machine) => (
                    <option key={machine.id} value={machine.id}>
                      {machine.name} ({formatNum(machine.ratedPowerKw, 1)} kW, max {formatNum(machine.maxTempC, 0)}°C)
                    </option>
                  ))}
                </select>
              </div>

              {previewTempCap !== null && (
                <div className="rounded-lg border border-teal-200 bg-teal-50 p-3 text-xs text-teal-900">
                  Computed safety ceiling{' '}
                  <span className="font-bold">T_cap = {formatNum(previewTempCap, 1)} °C</span>{' '}
                  (min of machine max and food safe limit).
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Fresh Batch Weight (kg)
                </label>
                <input
                  type="number"
                  step="0.1"
                  min="0.1"
                  required
                  value={batchWeightKg}
                  onChange={(e) => setBatchWeightKg(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal-500 focus:outline-none focus:ring-2 focus:ring-teal-200"
                />
                {createError?.fieldErrors?.batchWeightKg && (
                  <p className="mt-1 text-xs text-rose-600">{createError.fieldErrors.batchWeightKg}</p>
                )}
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={creating || !selectedFoodId || !selectedMachineId}
                  className="rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-700 disabled:opacity-60"
                >
                  {creating ? 'Creating...' : 'Create Batch (PLANNED)'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
