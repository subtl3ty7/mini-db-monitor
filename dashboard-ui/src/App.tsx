import { useEffect, useState } from 'react';
import { fetchTopQueries } from './api/api';
import { QueryChart } from './components/QueryChart';
import { TopQueries } from './components/TopQueries';
import type { SortKey, TopQuery } from './types';

export default function App() {
  const [rows, setRows] = useState<TopQuery[]>([]);
  const [sortKey, setSortKey] = useState<SortKey>('total_exec_time_ms');
  const [selected, setSelected] = useState<TopQuery | null>(null);
  const [refreshCount, setRefreshCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);
    fetchTopQueries(sortKey)
      .then(data => { if (!cancelled) setRows(data); })
      .catch(e => { if (!cancelled) setError(e.message); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [sortKey, refreshCount]);

  return (
    <main>
      <header>
        <div>
          <h1>DB monitor</h1>
          <p className="muted">Top 20 queries, last 15 minutes. Click a row for details.</p>
        </div>
        <button onClick={() => setRefreshCount(c => c + 1)} disabled={loading}>
          {loading ? 'Refreshing…' : 'Refresh'}
        </button>
      </header>

      <section className="card">
        {error ? <p role="alert" className="error">Could not load: {error}</p>
          : loading ? <p className="muted">Loading…</p>
          : rows.length === 0 ? <p className="muted">No data in the last 15 minutes. Is the collector running?</p>
          : <TopQueries rows={rows} sortKey={sortKey} onSort={setSortKey}
              selectedId={selected?.statement_id} onSelect={setSelected} />}
      </section>

      {selected && (
        <section className="card">
          <h2>History, last 15 minutes</h2>
          <QueryChart key={selected.statement_id} statementId={selected.statement_id}
            refreshCount={refreshCount} />
          <h2>Full query</h2>
          <pre>{selected.query}</pre>
        </section>
      )}
    </main>
  );
}