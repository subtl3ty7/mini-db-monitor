import type { SortKey, TopQuery } from '../types';

type Props = {
  rows: TopQuery[];
  sortKey: SortKey;
  onSort: (key: SortKey) => void;
  selectedId?: number;
  onSelect: (row: TopQuery) => void;
};

const columns: { key: SortKey; label: string; digits: number }[] = [
  { key: 'total_exec_time_ms', label: 'Total (ms)', digits: 0 },
  { key: 'mean_exec_time_ms', label: 'Mean (ms)', digits: 2 },
  { key: 'calls', label: 'Calls', digits: 0 },
];

export function TopQueries({ rows, sortKey, onSort, selectedId, onSelect }: Props) {
  return (
    <table>
      <thead>
        <tr>
          <th>Query</th>
          {columns.map(c => (
            <th key={c.key}>
              <button onClick={() => onSort(c.key)}>
                {c.label}{sortKey === c.key ? ' ▼' : ''}
              </button>
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {rows.map(row => (
          <tr key={row.statement_id} onClick={() => onSelect(row)}
              className={row.statement_id === selectedId ? 'selected' : undefined}>
            <td><code>{row.query.length > 100 ? row.query.slice(0, 100) + '…' : row.query}</code></td>
            {columns.map(c => <td key={c.key} align="right">{row[c.key].toFixed(c.digits)}</td>)}
          </tr>
        ))}
      </tbody>
    </table>
  );
}