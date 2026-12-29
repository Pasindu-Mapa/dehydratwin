import {
  Bar,
  CartesianGrid,
  ComposedChart,
  Legend,
  Line,
  ReferenceLine,
  ResponsiveContainer,
  Scatter,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import type { KineticsRun } from '../types/api';

interface KineticsChartProps {
  run: KineticsRun;
}

export function KineticsChart({ run }: KineticsChartProps) {
  const fittedCurve = run.params?.fittedCurve ?? [];
  const residuals = run.params?.residuals ?? [];

  const curveData = fittedCurve.map((pt) => ({
    timeMin: pt.timeMin,
    predictedMr: pt.predictedMr,
  }));

  const observedData = residuals.map((pt) => ({
    timeMin: pt.timeMin,
    observedMr: pt.observedMr,
  }));

  const residualData = residuals.map((pt) => ({
    timeMin: pt.timeMin,
    residual: pt.residual,
    observedMr: pt.observedMr,
    predictedMr: pt.predictedMr,
  }));

  const maxTime = Math.max(
    1,
    ...curveData.map((p) => p.timeMin),
    ...observedData.map((p) => p.timeMin),
  );

  return (
    <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">
      {/* Drying Curve: Smooth Fit vs Observed Points */}
      <div className="rounded-xl border border-slate-200 bg-white p-4">
        <div className="mb-3 flex items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-slate-900">
              Moisture Ratio Drying Curve ({run.bestModel})
            </h3>
            <p className="text-xs text-slate-500">
              Observed data points vs. fitted thin-layer model curve
            </p>
          </div>
          <span className="rounded-full bg-teal-50 px-2.5 py-0.5 text-xs font-semibold text-teal-700">
            R² = {Number(run.r2).toFixed(4)}
          </span>
        </div>

        <div className="h-72 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <ComposedChart margin={{ top: 10, right: 16, bottom: 20, left: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
              <XAxis
                dataKey="timeMin"
                type="number"
                domain={[0, maxTime]}
                tick={{ fontSize: 11, fill: '#475569' }}
                label={{
                  value: 'Time (min)',
                  position: 'insideBottom',
                  offset: -10,
                  style: { fontSize: 11, fill: '#475569' },
                }}
              />
              <YAxis
                domain={[0, 1.1]}
                tick={{ fontSize: 11, fill: '#475569' }}
                label={{
                  value: 'Moisture Ratio (MR)',
                  angle: -90,
                  position: 'insideLeft',
                  style: { fontSize: 11, fill: '#475569' },
                }}
              />
              <Tooltip
                formatter={(value: number, name: string) => [Number(value).toFixed(4), name]}
                labelFormatter={(label) => `Time: ${label} min`}
              />
              <Legend verticalAlign="top" height={28} wrapperStyle={{ fontSize: 11 }} />
              <Line
                data={curveData}
                type="monotone"
                dataKey="predictedMr"
                name={`Fitted (${run.bestModel})`}
                stroke="#0d9488"
                strokeWidth={2.5}
                dot={false}
                isAnimationActive={false}
              />
              <Scatter
                data={observedData}
                dataKey="observedMr"
                name="Observed MR"
                fill="#0f172a"
                isAnimationActive={false}
              />
            </ComposedChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Residual Plot */}
      <div className="rounded-xl border border-slate-200 bg-white p-4">
        <div className="mb-3 flex items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-slate-900">
              Residual Plot (Observed − Predicted)
            </h3>
            <p className="text-xs text-slate-500">
              Points clustered tightly around 0 indicate low systematic bias
            </p>
          </div>
          <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
            RMSE = {Number(run.rmse).toFixed(4)}
          </span>
        </div>

        <div className="h-72 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <ComposedChart
              data={residualData}
              margin={{ top: 10, right: 16, bottom: 20, left: 4 }}
            >
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
              <XAxis
                dataKey="timeMin"
                tick={{ fontSize: 11, fill: '#475569' }}
                label={{
                  value: 'Time (min)',
                  position: 'insideBottom',
                  offset: -10,
                  style: { fontSize: 11, fill: '#475569' },
                }}
              />
              <YAxis
                tick={{ fontSize: 11, fill: '#475569' }}
                label={{
                  value: 'Residual (MR)',
                  angle: -90,
                  position: 'insideLeft',
                  style: { fontSize: 11, fill: '#475569' },
                }}
              />
              <Tooltip
                formatter={(value: number, name: string) => [Number(value).toFixed(5), name]}
                labelFormatter={(label) => `Time: ${label} min`}
              />
              <ReferenceLine y={0} stroke="#334155" strokeWidth={1.5} />
              <Bar
                dataKey="residual"
                name="Residual"
                fill="#6366f1"
                radius={[3, 3, 0, 0]}
                maxBarSize={24}
                isAnimationActive={false}
              />
            </ComposedChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
}
