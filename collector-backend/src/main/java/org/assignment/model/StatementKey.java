package org.assignment.model;

/** Identity of one row in pg_stat_statements; queryId alone is not unique. */
public record StatementKey(long userId, long dbId, long queryId, boolean topLevel) {
}
