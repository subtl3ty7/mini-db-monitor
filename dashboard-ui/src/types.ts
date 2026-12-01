export type TopQuery = {
  statement_id: number;
  query: string;
  calls: number;
  total_exec_time_ms: number;
  mean_exec_time_ms: number;
};

export type SeriesPoint = {
  statement_id: number;
  interval_end: string;
  calls: number;
  mean_exec_time_ms: number;
};

export type SortKey = 'total_exec_time_ms' | 'mean_exec_time_ms' | 'calls';