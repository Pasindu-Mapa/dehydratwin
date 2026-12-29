import { Edit3, Info, Plus, UserPlus, X } from 'lucide-react';
import React, { useCallback, useEffect, useState } from 'react';
import { authApi, extractApiError, formatNum, profileApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type {
  FoodProfile,
  MachineProfile,
  ParsedApiError,
  Role,
} from '../types/api';

export function ProfilesPage() {
  const { isAdmin } = useAuth();
  const [tab, setTab] = useState<'machines' | 'foods' | 'users'>('machines');
  const [machines, setMachines] = useState<MachineProfile[]>([]);
  const [foods, setFoods] = useState<FoodProfile[]>([]);
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<ParsedApiError | null>(null);

  // Machine modal
  const [machineModalOpen, setMachineModalOpen] = useState(false);
  const [editingMachine, setEditingMachine] = useState<MachineProfile | null>(null);
  const [mForm, setMForm] = useState({
    name: '',
    dryerType: 'ELECTRIC_TRAY_DRYER',
    trayCount: '12',
    maxTempC: '80',
    ratedPowerKw: '2.5',
    electricityRateLkrPerKwh: '45',
  });
  const [formError, setFormError] = useState<ParsedApiError | null>(null);
  const [saving, setSaving] = useState(false);

  // Food modal
  const [foodModalOpen, setFoodModalOpen] = useState(false);
  const [editingFood, setEditingFood] = useState<FoodProfile | null>(null);
  const [fForm, setFForm] = useState({
    name: '',
    category: 'VEGETABLE',
    targetAwMax: '0.60',
    maxSafeTempC: '65',
  });

  // Register User state (OWNER_ADMIN only)
  const [uForm, setUForm] = useState<{
    fullName: string;
    email: string;
    password: string;
    role: Role;
  }>({ fullName: '', email: '', password: '', role: 'OPERATOR' });
  const [userCreatedMsg, setUserCreatedMsg] = useState<string | null>(null);
  const [userError, setUserError] = useState<ParsedApiError | null>(null);

  const loadProfiles = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [mList, fList] = await Promise.all([
        profileApi.listMachines(),
        profileApi.listFoods(),
      ]);
      setMachines(mList);
      setFoods(fList);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadProfiles();
  }, [loadProfiles]);

  const openMachineModal = (machine?: MachineProfile) => {
    setFormError(null);
    if (machine) {
      setEditingMachine(machine);
      setMForm({
        name: machine.name,
        dryerType: machine.dryerType,
        trayCount: String(machine.trayCount),
        maxTempC: String(machine.maxTempC),
        ratedPowerKw: String(machine.ratedPowerKw),
        electricityRateLkrPerKwh: String(machine.electricityRateLkrPerKwh),
      });
    } else {
      setEditingMachine(null);
      setMForm({
        name: '',
        dryerType: 'ELECTRIC_TRAY_DRYER',
        trayCount: '12',
        maxTempC: '80',
        ratedPowerKw: '2.5',
        electricityRateLkrPerKwh: '45',
      });
    }
    setMachineModalOpen(true);
  };

  const handleSaveMachine = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    setSaving(true);
    try {
      const payload = {
        name: mForm.name,
        dryerType: mForm.dryerType,
        trayCount: Number(mForm.trayCount),
        maxTempC: Number(mForm.maxTempC),
        ratedPowerKw: Number(mForm.ratedPowerKw),
        electricityRateLkrPerKwh: Number(mForm.electricityRateLkrPerKwh),
      };
      if (editingMachine) {
        await profileApi.updateMachine(editingMachine.id, payload);
        setNotice(`Updated machine profile "${payload.name}" (logged to audit_events).`);
      } else {
        await profileApi.createMachine(payload);
        setNotice(`Created machine profile "${payload.name}" (logged to audit_events).`);
      }
      setMachineModalOpen(false);
      await loadProfiles();
    } catch (err) {
      setFormError(extractApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const openFoodModal = (food?: FoodProfile) => {
    setFormError(null);
    if (food) {
      setEditingFood(food);
      setFForm({
        name: food.name,
        category: food.category,
        targetAwMax: String(food.targetAwMax),
        maxSafeTempC: String(food.maxSafeTempC),
      });
    } else {
      setEditingFood(null);
      setFForm({
        name: '',
        category: 'VEGETABLE',
        targetAwMax: '0.60',
        maxSafeTempC: '65',
      });
    }
    setFoodModalOpen(true);
  };

  const handleSaveFood = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    setSaving(true);
    try {
      const payload = {
        name: fForm.name,
        category: fForm.category,
        targetAwMax: Number(fForm.targetAwMax),
        maxSafeTempC: Number(fForm.maxSafeTempC),
      };
      if (editingFood) {
        await profileApi.updateFood(editingFood.id, payload);
        setNotice(`Updated food profile "${payload.name}" (logged to audit_events).`);
      } else {
        await profileApi.createFood(payload);
        setNotice(`Created food profile "${payload.name}" (logged to audit_events).`);
      }
      setFoodModalOpen(false);
      await loadProfiles();
    } catch (err) {
      setFormError(extractApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleRegisterUser = async (e: React.FormEvent) => {
    e.preventDefault();
    setUserError(null);
    setUserCreatedMsg(null);
    setSaving(true);
    try {
      const created = await authApi.register(uForm);
      setUserCreatedMsg(`Registered ${created.email} (${created.role}).`);
      setUForm({ fullName: '', email: '', password: '', role: 'OPERATOR' });
    } catch (err) {
      setUserError(extractApiError(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Machines, Foods &amp; Access Profiles
          </h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Mechanical dryer ratings, electricity tariffs (LKR/kWh), and HACCP critical aw limits
          </p>
        </div>
        {isAdmin && tab === 'machines' && (
          <button
            type="button"
            onClick={() => openMachineModal()}
            className="inline-flex items-center gap-2 rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-700"
          >
            <Plus className="h-4 w-4" />
            Add Machine
          </button>
        )}
        {isAdmin && tab === 'foods' && (
          <button
            type="button"
            onClick={() => openFoodModal()}
            className="inline-flex items-center gap-2 rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-700"
          >
            <Plus className="h-4 w-4" />
            Add Food Profile
          </button>
        )}
      </div>

      {!isAdmin && (
        <div className="flex items-start gap-2.5 rounded-xl border border-sky-200 bg-sky-50 p-3.5 text-sm text-sky-900">
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-sky-600" />
          <span>
            <strong>Read-Only View:</strong> Only <span className="font-semibold">OWNER_ADMIN</span>{' '}
            can modify machine specs, electricity rates, or critical Water Activity (aw) limits.
          </span>
        </div>
      )}

      {notice && (
        <div className="flex items-center justify-between rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-sm text-emerald-800">
          <span>{notice}</span>
          <button type="button" onClick={() => setNotice(null)} className="text-emerald-600">
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 p-3.5 text-sm text-rose-800">
          {error.message}
        </div>
      )}

      {/* Tabs */}
      <div className="flex gap-2 border-b border-slate-200">
        <button
          type="button"
          onClick={() => setTab('machines')}
          className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            tab === 'machines'
              ? 'border-teal-600 text-teal-700'
              : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          Machine Profiles ({machines.length})
        </button>
        <button
          type="button"
          onClick={() => setTab('foods')}
          className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            tab === 'foods'
              ? 'border-teal-600 text-teal-700'
              : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          Food Safety Profiles ({foods.length})
        </button>
        {isAdmin && (
          <button
            type="button"
            onClick={() => setTab('users')}
            className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
              tab === 'users'
                ? 'border-teal-600 text-teal-700'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            Register User
          </button>
        )}
      </div>

      {/* Machines Table */}
      {tab === 'machines' && (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
          <table className="w-full min-w-[700px] text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Machine Name</th>
                <th className="px-4 py-3">Dryer Type</th>
                <th className="px-4 py-3">Trays</th>
                <th className="px-4 py-3">Max Temp</th>
                <th className="px-4 py-3">Rated Power</th>
                <th className="px-4 py-3">Tariff (LKR/kWh)</th>
                {isAdmin && <th className="px-4 py-3 text-right">Edit</th>}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr>
                  <td colSpan={7} className="px-4 py-8 text-center text-slate-500">
                    Loading...
                  </td>
                </tr>
              ) : (
                machines.map((m) => (
                  <tr key={m.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-semibold text-slate-900">{m.name}</td>
                    <td className="px-4 py-3 text-xs text-slate-600">{m.dryerType}</td>
                    <td className="px-4 py-3">{m.trayCount}</td>
                    <td className="px-4 py-3">{formatNum(m.maxTempC, 1)} °C</td>
                    <td className="px-4 py-3">{formatNum(m.ratedPowerKw, 2)} kW</td>
                    <td className="px-4 py-3 font-medium">LKR {formatNum(m.electricityRateLkrPerKwh, 2)}</td>
                    {isAdmin && (
                      <td className="px-4 py-3 text-right">
                        <button
                          type="button"
                          onClick={() => openMachineModal(m)}
                          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                          Edit
                        </button>
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}

      {/* Foods Table */}
      {tab === 'foods' && (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
          <table className="w-full min-w-[600px] text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Food Commodity</th>
                <th className="px-4 py-3">Category</th>
                <th className="px-4 py-3">Target Max aw (CCP Limit)</th>
                <th className="px-4 py-3">Max Safe Temp</th>
                {isAdmin && <th className="px-4 py-3 text-right">Edit</th>}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr>
                  <td colSpan={5} className="px-4 py-8 text-center text-slate-500">
                    Loading...
                  </td>
                </tr>
              ) : (
                foods.map((f) => (
                  <tr key={f.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-semibold text-slate-900">{f.name}</td>
                    <td className="px-4 py-3 text-xs text-slate-600">{f.category}</td>
                    <td className="px-4 py-3 font-semibold text-emerald-700">
                      &le; {formatNum(f.targetAwMax, 4)}
                    </td>
                    <td className="px-4 py-3">{formatNum(f.maxSafeTempC, 1)} °C</td>
                    {isAdmin && (
                      <td className="px-4 py-3 text-right">
                        <button
                          type="button"
                          onClick={() => openFoodModal(f)}
                          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                          Edit
                        </button>
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}

      {/* Register User Panel (OWNER_ADMIN only) */}
      {isAdmin && tab === 'users' && (
        <div className="max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2 text-base font-bold text-slate-900">
            <UserPlus className="h-5 w-5 text-teal-600" />
            Register New User Account
          </div>
          <p className="mt-1 text-xs text-slate-500">
            Backed by <code className="rounded bg-slate-100 px-1">POST /api/v1/auth/register</code>{' '}
            (OWNER_ADMIN only).
          </p>
          <form onSubmit={handleRegisterUser} className="mt-4 space-y-3.5">
            {userCreatedMsg && (
              <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-xs font-medium text-emerald-800">
                {userCreatedMsg}
              </div>
            )}
            {userError && (
              <div className="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-800">
                {userError.message}
              </div>
            )}
            <div>
              <label className="block text-xs font-semibold text-slate-700">Full Name</label>
              <input
                type="text"
                required
                value={uForm.fullName}
                onChange={(e) => setUForm({ ...uForm, fullName: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700">Email</label>
              <input
                type="email"
                required
                value={uForm.email}
                onChange={(e) => setUForm({ ...uForm, email: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
              {userError?.fieldErrors?.email && (
                <p className="mt-1 text-xs text-rose-600">{userError.fieldErrors.email}</p>
              )}
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Password (min 8 characters)
              </label>
              <input
                type="password"
                required
                minLength={8}
                value={uForm.password}
                onChange={(e) => setUForm({ ...uForm, password: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
              {userError?.fieldErrors?.password && (
                <p className="mt-1 text-xs text-rose-600">{userError.fieldErrors.password}</p>
              )}
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700">Role</label>
              <select
                value={uForm.role}
                onChange={(e) => setUForm({ ...uForm, role: e.target.value as Role })}
                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="OPERATOR">OPERATOR</option>
                <option value="OWNER_ADMIN">OWNER_ADMIN</option>
              </select>
            </div>
            <button
              type="submit"
              disabled={saving}
              className="rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-700 disabled:opacity-60"
            >
              {saving ? 'Registering...' : 'Create User'}
            </button>
          </form>
        </div>
      )}

      {/* Machine Modal */}
      {machineModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-200 pb-3">
              <h2 className="text-lg font-bold text-slate-900">
                {editingMachine ? 'Edit Machine Profile' : 'Add Machine Profile'}
              </h2>
              <button type="button" onClick={() => setMachineModalOpen(false)}>
                <X className="h-5 w-5 text-slate-400" />
              </button>
            </div>
            <form onSubmit={handleSaveMachine} className="mt-4 space-y-3">
              {formError && (
                <div className="rounded-lg border border-rose-200 bg-rose-50 p-2.5 text-xs text-rose-800">
                  {formError.message}
                </div>
              )}
              <div>
                <label className="block text-xs font-semibold text-slate-700">Name</label>
                <input
                  required
                  value={mForm.name}
                  onChange={(e) => setMForm({ ...mForm, name: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                {formError?.fieldErrors?.name && (
                  <p className="mt-1 text-xs text-rose-600">{formError.fieldErrors.name}</p>
                )}
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">Dryer Type</label>
                <select
                  value={mForm.dryerType}
                  onChange={(e) => setMForm({ ...mForm, dryerType: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                >
                  <option value="ELECTRIC_TRAY_DRYER">ELECTRIC_TRAY_DRYER</option>
                  <option value="CONVECTION_CABINET_DRYER">CONVECTION_CABINET_DRYER</option>
                  <option value="HEAT_PUMP_DRYER">HEAT_PUMP_DRYER</option>
                </select>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700">Tray Count</label>
                  <input
                    type="number"
                    min="1"
                    required
                    value={mForm.trayCount}
                    onChange={(e) => setMForm({ ...mForm, trayCount: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700">Max Temp (°C)</label>
                  <input
                    type="number"
                    step="0.1"
                    required
                    value={mForm.maxTempC}
                    onChange={(e) => setMForm({ ...mForm, maxTempC: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700">Rated Power (kW)</label>
                  <input
                    type="number"
                    step="0.1"
                    required
                    value={mForm.ratedPowerKw}
                    onChange={(e) => setMForm({ ...mForm, ratedPowerKw: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700">LKR / kWh</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    required
                    value={mForm.electricityRateLkrPerKwh}
                    onChange={(e) =>
                      setMForm({ ...mForm, electricityRateLkrPerKwh: e.target.value })
                    }
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setMachineModalOpen(false)}
                  className="rounded-lg border border-slate-200 px-4 py-2 text-sm text-slate-700"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-700 disabled:opacity-60"
                >
                  {saving ? 'Saving...' : 'Save Machine'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Food Modal */}
      {foodModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-200 pb-3">
              <h2 className="text-lg font-bold text-slate-900">
                {editingFood ? 'Edit Food Profile' : 'Add Food Profile'}
              </h2>
              <button type="button" onClick={() => setFoodModalOpen(false)}>
                <X className="h-5 w-5 text-slate-400" />
              </button>
            </div>
            <form onSubmit={handleSaveFood} className="mt-4 space-y-3">
              {formError && (
                <div className="rounded-lg border border-rose-200 bg-rose-50 p-2.5 text-xs text-rose-800">
                  {formError.message}
                </div>
              )}
              <div>
                <label className="block text-xs font-semibold text-slate-700">Commodity Name</label>
                <input
                  required
                  value={fForm.name}
                  onChange={(e) => setFForm({ ...fForm, name: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">Category</label>
                <input
                  required
                  value={fForm.category}
                  onChange={(e) => setFForm({ ...fForm, category: e.target.value })}
                  placeholder="VEGETABLE, FRUIT, MUSHROOM, SPICE"
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Target Max aw (0–1)
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    max="0.99"
                    required
                    value={fForm.targetAwMax}
                    onChange={(e) => setFForm({ ...fForm, targetAwMax: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                  {formError?.fieldErrors?.targetAwMax && (
                    <p className="mt-1 text-xs text-rose-600">
                      {formError.fieldErrors.targetAwMax}
                    </p>
                  )}
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Max Safe Temp (°C)
                  </label>
                  <input
                    type="number"
                    step="0.1"
                    min="1"
                    required
                    value={fForm.maxSafeTempC}
                    onChange={(e) => setFForm({ ...fForm, maxSafeTempC: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setFoodModalOpen(false)}
                  className="rounded-lg border border-slate-200 px-4 py-2 text-sm text-slate-700"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-700 disabled:opacity-60"
                >
                  {saving ? 'Saving...' : 'Save Food'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
