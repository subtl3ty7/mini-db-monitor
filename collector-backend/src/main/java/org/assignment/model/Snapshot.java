package org.assignment.model;

import java.time.Instant;
import java.util.Map;

/**
 * @param capturedAt database time of this reading
 * @param statsReset last full reset of pg_stat_statements
 */
public record Snapshot(Instant capturedAt, Instant statsReset, Map<StatementKey, StatementStats> statements) {
    public Snapshot {
        statements = Map.copyOf(statements);
    }
}
