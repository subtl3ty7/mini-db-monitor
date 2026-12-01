package org.assignment.model;

import java.time.Instant;

/** What one statement did between two polls. */
public record Delta(StatementKey key, String query, Instant intervalStart, Instant intervalEnd, long calls,
                    double totalExecTimeMs) {
}
