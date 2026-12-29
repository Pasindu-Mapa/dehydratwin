import { Filter, Lock, RefreshCw } from 'lucide-react';
import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { auditApi, extractApiError, formatDateTime } from '../api/client';
import type { AuditEvent, ParsedApiError } from '../types/api';

const EVENT_TYPES = [
  '',
  'BATCH_CREATED',
  'BATCH_STATUS_CHANGED',
  'KINETICS_MODEL_FIT_RUN',
  'CCP_CHECK_PASSED',
  'CCP_BREACH_HOLD',
  'CORRECTIVE_ACTION_SUBMITTED',
  'BATCH_APPROVED',
  'BATCH_REJECTED',
  'MACHINE_PROFILE_CREATED',
  'MACHINE_PROFILE_UPDATED',
  'FOOD_PROFILE_CREATED',
  'FOOD_PROFILE_UPDATED',
];

export function AuditLogPage() {
  const [events, setEvents] = useState<AuditEvent[]>([]);
  const [batchIdFilter, setBatchIdFilter] = useState('');
  const [eventTypeFilter, setEventTypeFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<ParsedApiError | null>(null);

  const loadEvents = useCallback(async (batchId?: string, eventType?: string) => {
    setLoading(true);
    setError(null);
    try {
      const data = await auditApi.list({ batchId, eventType });
      setEvents(data);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadEvents();
  }, [loadEvents]);

  const handleApply = (e: React.FormEvent) => {
    e.preventDefault();
    loadEvents(batchIdFilter, eventTypeFilter);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Immutable Audit Log</h1>
          <p className="mt-0.5 text-sm text-slate-500">
            OWNER_ADMIN-only view of all critical HACCP, profile, and modeling events
          </p>
        </div>
        <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-800 ring-1 ring-inset ring-emerald-200">
          <Lock className="h-3.5 w-3.5" />
          Append-Only (DB Trigger Enforced)
        </span>
      </div>

      {/* Filter Bar */}
      <form
        onSubmit={handleApply}
        className="flex flex-wrap items-end gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm"
      >
        <div>
          <label className="block text-xs font-semibold text-slate-700">Batch ID</label>
          <input
            type="number"
            min="1"
            placeholder="All"
            value={batchIdFilter}
            onChange={(e) => setBatchIdFilter(e.target.value)}
            className="mt-1 w-32 rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-700">Event Type</label>
          <select
            value={eventTypeFilter}
            onChange={(e) => setEventTypeFilter(e.target.value)}
            className="mt-1 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
          >
            <option value="">All Events</option>
            {EVENT_TYPES.filter(Boolean).map((et) => (
              <option key={et} value={et}>
                {et}
              </option>
            ))}
          </select>
        </div>
        <button
          type="submit"
          className="inline-flex items-center gap-1.5 rounded-lg bg-teal-600 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-700"
        >
          <Filter className="h-4 w-4" />
          Apply Filters
        </button>
        <button
          type="button"
          onClick={() => {
            setBatchIdFilter('');
            setEventTypeFilter('');
            loadEvents('', '');
          }}
          className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-2 text-sm font-medium text-slate-600 hover:bg-slate-50"
        >
          <RefreshCw className="h-4 w-4" />
          Reset
        </button>
      </form>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">
          {error.message}
        </div>
      )}

      <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
        <table className="w-full min-w-[820px] text-left text-xs">
          <thead className="border-b border-slate-200 bg-slate-50 font-semibold uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-3">Timestamp</th>
              <th className="px-4 py-3">Event Type</th>
              <th className="px-4 py-3">Batch</th>
              <th className="px-4 py-3">Actor</th>
              <th className="px-4 py-3">Correlation ID</th>
              <th className="px-4 py-3">Summary</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr>
                <td colSpan={6} className="px-4 py-10 text-center text-slate-500">
                  Loading audit events...
                </td>
              </tr>
            ) : events.length === 0 ? (
              <tr>
                <td colSpan={6} className="px-4 py-10 text-center text-slate-400">
                  No audit events match the selected filters.
                </td>
              </tr>
            ) : (
              events.map((ev) => (
                <tr key={ev.id} className="hover:bg-slate-50">
                  <td className="whitespace-nowrap px-4 py-3 text-slate-500">
                    {formatDateTime(ev.createdAt)}
                  </td>
                  <td className="whitespace-nowrap px-4 py-3">
                    <span className="rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] font-bold text-slate-800">
                      {ev.eventType}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    {ev.batchId ? (
                      <Link
                        to={`/batches/${ev.batchId}`}
                        className="font-semibold text-teal-700 hover:underline"
                      >
                        #{ev.batchId}
                      </Link>
                    ) : (
                      <span className="text-slate-400">—</span>
                    )}
                  </td>
                  <td className="px-4 py-3">
                    <div className="font-medium text-slate-800">{ev.actorEmail}</div>
                    <div className="text-[10px] font-semibold uppercase text-slate-500">
                      {ev.actorRole}
                    </div>
                  </td>
                  <td className="px-4 py-3 font-mono text-[11px] text-slate-500">
                    {ev.correlationId}
                  </td>
                  <td className="px-4 py-3 text-slate-700">{ev.summary}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
