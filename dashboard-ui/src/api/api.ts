import { supabase } from './supabase';
import type { SeriesPoint, SortKey, TopQuery } from '../types';

export async function fetchTopQueries(sortKey: SortKey): Promise<TopQuery[]> {
  const { data, error } = await supabase
    .from('top_queries_15m')
    .select('*')
    .order(sortKey, { ascending: false })
    .limit(20);
  if (error) throw error;
  return data;
}

export async function fetchSeries(statementId: number): Promise<SeriesPoint[]> {
  const { data, error } = await supabase
    .from('intervals_15m')
    .select('*')
    .eq('statement_id', statementId)
    .order('interval_end', { ascending: true });
  if (error) throw error;
  return data;
}