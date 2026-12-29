import { Flame, Lock, ShieldCheck } from 'lucide-react';
import React, { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { ParsedApiError } from '../types/api';

export function LoginPage() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = (location.state as { from?: string } | null)?.from || '/';

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<ParsedApiError | null>(null);

  if (isAuthenticated) {
    return <Navigate to={redirectTo} replace />;
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login({ email: email.trim(), password });
      navigate(redirectTo, { replace: true });
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (demoEmail: string, demoPassword: string) => {
    setEmail(demoEmail);
    setPassword(demoPassword);
    setError(null);
  };

  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-gradient-to-br from-slate-50 via-teal-50/40 to-slate-100 px-4 py-12">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-lg shadow-slate-200/60">
        <div className="mb-6 flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-teal-600 text-white shadow-sm">
            <Flame className="h-6 w-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold tracking-tight text-slate-900">DehydraTwin</h1>
            <p className="text-xs font-medium text-slate-500">
              Machine Dehydration Optimizer &amp; HACCP Traceability
            </p>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          {error && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-800">
              <div className="font-semibold">{error.message}</div>
              {error.correlationId && (
                <div className="mt-1 font-mono text-[11px] text-rose-600">
                  cid: {error.correlationId}
                </div>
              )}
            </div>
          )}

          <div>
            <label htmlFor="email" className="block text-xs font-semibold text-slate-700">
              Email Address
            </label>
            <input
              id="email"
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="operator@dehydratwin.local"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none transition focus:border-teal-500 focus:ring-2 focus:ring-teal-200"
            />
            {error?.fieldErrors?.email && (
              <p className="mt-1 text-xs text-rose-600">{error.fieldErrors.email}</p>
            )}
          </div>

          <div>
            <label htmlFor="password" className="block text-xs font-semibold text-slate-700">
              Password
            </label>
            <input
              id="password"
              type="password"
              required
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none transition focus:border-teal-500 focus:ring-2 focus:ring-teal-200"
            />
            {error?.fieldErrors?.password && (
              <p className="mt-1 text-xs text-rose-600">{error.fieldErrors.password}</p>
            )}
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="flex w-full items-center justify-center gap-2 rounded-lg bg-teal-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-teal-700 disabled:opacity-60"
          >
            <Lock className="h-4 w-4" />
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        {/* Local Demo Account Reference */}
        <div className="mt-6 rounded-xl border border-dashed border-slate-300 bg-slate-50 p-3.5">
          <div className="flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wide text-slate-600">
            <ShieldCheck className="h-3.5 w-3.5 text-teal-600" />
            Local Development Demo Accounts
          </div>
          <p className="mt-1 text-[11px] text-slate-500">
            For local evaluation only. Click a button to pre-fill credentials:
          </p>
          <div className="mt-2.5 grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => fillDemo('operator@dehydratwin.local', 'Operator@123')}
              className="rounded-lg border border-sky-200 bg-white px-2.5 py-2 text-left text-[11px] hover:bg-sky-50"
            >
              <div className="font-bold text-sky-800">OPERATOR</div>
              <div className="truncate text-slate-500">operator@...local</div>
            </button>
            <button
              type="button"
              onClick={() => fillDemo('admin@dehydratwin.local', 'Admin@123')}
              className="rounded-lg border border-emerald-200 bg-white px-2.5 py-2 text-left text-[11px] hover:bg-emerald-50"
            >
              <div className="font-bold text-emerald-800">OWNER_ADMIN</div>
              <div className="truncate text-slate-500">admin@...local</div>
            </button>
          </div>
        </div>
      </div>

      <p className="mt-6 text-center text-xs text-slate-500">
        Mechanical Hot-Air &amp; Heat-Pump Dehydration Only · Water Activity (aw) HACCP Control
      </p>
    </div>
  );
}
