# Home Assignment: Mini Database Monitor

## Index

- [Purpose](#purpose)
- [Components](#components)
- [External DB Provider](#external-db-provider)
- [High-Level Architecture and ADRs](#high-level-architecture-and-adrs)
- [Testing Strategy and Use Case Coverage](#testing-strategy-and-use-case-coverage)
- [AI Usage](#ai-usage)
- [How to Run](#how-to-run)
- [Brainstorming and Next Steps](#brainstorming-and-next-steps)

## Purpose

An online shop's PostgreSQL database is "sometimes slow". This tool shows **which queries** cost the most and **since when** they behave differently.

## Components

### 1. Collector

Java application that reads `pg_stat_statements` every N seconds (default 15), computes what happened since the previous poll and stores it in the `monitoring` schema.

### 2. Dashboard UI

React and TypeScript page (Vite, `supabase-js`, Recharts):

- Top 20 queries of the last 15 minutes, sortable by total time, mean time and calls
- Click a row to see mean latency and calls per interval, plus the full SQL
- Loading, empty and error states, and a refresh button

## External DB Provider

### Supabase (DB)

Supabase free tier, connected through the **Session pooler** (port 5432, IPv4). Its Data API lets the UI read the `monitoring` schema without a custom backend.

## High-Level Architecture and ADRs

![Architecture](docs/architecture.png)

![Collector classes](docs/collector-classes.png)

![One poll cycle](docs/poll-sequence.png)

### ADR 1: Sequential polling

Read, calculate and write run on one thread with `scheduleWithFixedDelay`, so polls never overlap. The baseline advances only after a successful commit. **Trade-off:** slow writes make intervals longer. If writes ever delayed polling, a bounded queue with retries would be a good idea.

### ADR 2: Delta and reset logic

`pg_stat_statements` counters are cumulative, so only differences are stored.

| Case | Behaviour |
|---|---|
| First poll after start | Baseline only, nothing is written |
| Normal interval | current minus previous |
| New statement | Current values are the delta |
| `stats_reset` changed | Current values are the delta |
| Calls or total time went down | Treated as a reset |
| No calls in the interval | No row |

**Limitations:** activity between the last poll and a reset is lost. Activity while the collector is stopped is not recorded, because the baseline is kept in memory.

### ADR 3: Table design

- `monitoring.statements`: one row per (`user_id`, `db_id`, `query_id`, `top_level`), so the SQL text is stored once.
- `monitoring.statement_intervals`: calls and total time per statement and interval. Mean is not stored; it is total divided by calls.
- The UI identifies statements by a surrogate `id`, because JavaScript can round 64-bit `query_id` values.
- Views `top_queries_15m` and `intervals_15m` keep aggregation and the time window in the database.
- All timestamps come from the database clock.

### ADR 4: Plain JDBC, no framework or pool

A few queries every 15 seconds do not justify an ORM or a pool. A connection is opened per read and per write. **Trade-off:** extra connection setup on each poll.

### ADR 5: Excluding the collector's own queries

Collector queries carry a `/* db-monitor */` comment, which the reader filters out. **Known gap:** statements issued by the JDBC driver or the pooler (such as `SET application_name` or `DISCARD ALL`) carry no tag and can still appear.

### ADR 6: Fail-fast configuration

Missing or invalid settings stop startup, so the collector never runs with settings you did not ask for.

### Security

Credentials come from environment variables. The UI uses only the publishable key. Anyone with that key can read the `monitoring` data, including query text. That is acceptable for demo data; production would require authentication.

## Testing Strategy and Use Case Coverage

Automated tests cover the delta rules (`DeltaCalculatorTest`) and the baseline handling (`OrchestratorTest`, with hand-written fakes). The JDBC adapters are verified manually against Supabase.

| # | User story | Verification |
|---|---|---|
| 1 | As an on-call engineer, I can see which query consumed the most database time in the last 15 minutes. | Manual: with `load.js run`, the lock-waiting `UPDATE products`, the `order_items` sum and the weekly report ranked highest by total time. |
| 2 | As an on-call engineer, I can trust the numbers after a statistics reset. | Automated: reset tests. Manual: `load.js reset` during load; the affected interval had 83 calls instead of about 186, with no negative values or spikes. |
| 3 | As an on-call engineer, I can see since when a query became slower. | Manual: `load.js regress` / `heal` on the orders-by-customer query, visible via a spike in the chart. |
| 4 | As an on-call engineer, a failed database write does not silently lose an interval. | Automated: Test `failedWriteKeepsTheBaseline`. |
| 5 | As an on-call engineer, a statement that appears for the first time is counted correctly. | Automated: Test `newStatementIsRecordedWithItsFullValues`. |

## AI Usage

I used Claude (Anthropic) for:

- For some SQL queries as well as creating diagnostic queries within Supabase
- Writing much of the React code and CSS
- Reviewing this README, formatting and organizing

## How to Run

**Requirements:** JDK 25, Maven, Node.js 22+, a Supabase project.

### 1. Database

1. Run `db/supabase-expose-monitoring.sql` (from the assignment repository) in the SQL Editor.
2. Run `db/monitoring.sql`(file is within this repository) in the SQL Editor.
3. Add `monitoring` to **Exposed schemas** in the Data API settings.
4. Seed and start the load with the [assignment scripts](https://github.com/maayanosh/mini-database-monitor-assignment).

### 2. Collector

| Variable | Required | Example |
|---|---|---|
| `DB_URL` | yes | `jdbc:postgresql://HOST:5432/postgres?sslmode=require` |
| `DB_USER` | yes | `postgres.PROJECT_REF` |
| `DB_PASS` | yes | your database password |
| `POLL_SECONDS` | no (default 15) | `15` |

Set them in your shell or IDE run configuration (`.env` files are not loaded by the collector), then:

```bash
mvn test
mvn compile exec:java "-Dexec.mainClass=org.assignment.Main"
```

### 3. Dashboard

Create `ui/.env.local`:

```
VITE_SUPABASE_URL=https://PROJECT_REF.supabase.co
VITE_SUPABASE_ANON_KEY=your-publishable-key
```

```bash
cd ui
npm install
npm run dev
```

## Brainstorming and Next Steps

Considered ideas, but left out due to scope:

- A connection pool (HikariCP), useful with more databases or shorter intervals
- A possible bounded queue between reading and writing (see ADR 1)

With more time:

- Filter out the JDBC driver and pooler statements
- Retention: delete or roll up old intervals
- Cache statement ids to reduce round trips per write
- Persist the baseline so a restart does not lose activity
- Time window selector (5 / 15 / 60 minutes) and auto-refresh
- Integration tests for the JDBC adapters
