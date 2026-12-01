package org.assignment.model;

/** Cumulative counters since the last reset, not per-interval values. */
public record StatementStats(String query, long calls, double totalExecTimeMs) {
}
