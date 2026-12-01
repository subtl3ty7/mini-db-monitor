import { useEffect, useState } from 'react';
import { Bar, CartesianGrid, ComposedChart, Legend, Line, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { fetchSeries } from '../api/api';
import type { SeriesPoint } from '../types';

type Props = { statementId: number; refreshCount: number };

const formatTime = (ms: number) => new Date(ms).toLocaleTimeString();

export function QueryChart({ statementId, refreshCount }: Props) {
  const [points, setPoints] = useState<SeriesPoint[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);
    fetchSeries(statementId)
      .then(data => { if (!cancelled) setPoints(data); })
      .catch(e => { if (!cancelled) setError(e.message); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [statementId, refreshCount]);

  if (error) return <p role="alert" className="error">Could not load chart: {error}</p>;
  if (loading) return <p className="muted">Loading chart…</p>;
  if (points.length === 0) return <p className="muted">This query did not run in the last 15 minutes.</p>;

  const data = points.map(p => ({ ...p, time: new Date(p.interval_end).getTime() }));

  return (
    <ResponsiveContainer width="100%" height={300}>
      <ComposedChart data={data}>
        <CartesianGrid strokeDasharray="3 3" />
        <XAxis dataKey="time" type="number" domain={['dataMin', 'dataMax']}
          tickFormatter={formatTime} padding={{ left: 12, right: 12 }} />
        <YAxis yAxisId="mean" width={70}
          label={{ value: 'Mean (ms)', angle: -90, position: 'insideLeft' }} />
        <YAxis yAxisId="calls" orientation="right" width={70} allowDecimals={false}
          label={{ value: 'Calls', angle: 90, position: 'insideRight' }} />
        <Tooltip labelFormatter={label => formatTime(Number(label))}
          formatter={value => Number(value).toLocaleString(undefined, { maximumFractionDigits: 2 })} />
        <Legend />
        <Bar yAxisId="calls" dataKey="calls" name="Calls" fill="#b6d4fe" barSize={6} />
        <Line yAxisId="mean" dataKey="mean_exec_time_ms" name="Mean latency (ms)"
          stroke="#cf222e" strokeWidth={2} />
      </ComposedChart>
    </ResponsiveContainer>
  );
}