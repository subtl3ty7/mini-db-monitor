create table if not exists monitoring.statements (
  id         bigint generated always as identity primary key,
  user_id    bigint  not null,
  db_id      bigint  not null,
  query_id   bigint  not null,
  top_level  boolean not null,
  query      text    not null,
  unique (user_id, db_id, query_id, top_level)
);

create table if not exists monitoring.statement_intervals (
  statement_id        bigint           not null references monitoring.statements(id),
  interval_start      timestamptz      not null,
  interval_end        timestamptz      not null,
  calls               bigint           not null check (calls > 0),
  total_exec_time_ms  double precision not null,
  primary key (statement_id, interval_start)
);

create index if not exists statement_intervals_end_idx
  on monitoring.statement_intervals (interval_end);

create or replace view monitoring.top_queries_15m as
select s.id as statement_id,
       s.query,
       sum(i.calls) as calls,
       sum(i.total_exec_time_ms) as total_exec_time_ms,
       sum(i.total_exec_time_ms) / sum(i.calls) as mean_exec_time_ms
from monitoring.statement_intervals i
join monitoring.statements s on s.id = i.statement_id
where i.interval_end > now() - interval '15 minutes'
group by s.id;

create or replace view monitoring.intervals_15m as
select statement_id, interval_end, calls,
       total_exec_time_ms / calls as mean_exec_time_ms
from monitoring.statement_intervals
where interval_end > now() - interval '15 minutes';