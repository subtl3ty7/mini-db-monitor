package org.assignment.adapter;

import org.assignment.model.Snapshot;
import org.assignment.model.StatementKey;
import org.assignment.model.StatementStats;
import org.assignment.service.StatsReader;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

public class PgStatsReader implements StatsReader {
    private static final String READ_STATS_QUERY = """
            SELECT /* db-monitor */ userid::bigint, dbid::bigint, queryid, toplevel, query, calls, total_exec_time
            FROM extensions.pg_stat_statements
            WHERE dbid = (SELECT oid FROM pg_database WHERE datname = current_database())
                AND queryId IS NOT NULL
                AND query NOT LIKE '%/* db-monitor */%'
                AND query NOT LIKE 'SET application_name = ''PostgreSQL JDBC Driver''%'
                AND query NOT LIKE 'SET extra_float_digits%'
            """;
    private static final String INFO_QUERY = """
            SELECT /* db-monitor */ clock_timestamp(), stats_reset
            FROM extensions.pg_stat_statements_info
            """;
    private final ConnectionProvider connectionProvider;

    public PgStatsReader(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public Snapshot readStats() {
        try (Connection con = connectionProvider.openConnection();
             PreparedStatement ps = con.prepareStatement(READ_STATS_QUERY);
             ResultSet rs = ps.executeQuery()) {
            Map<StatementKey, StatementStats> statements = new HashMap<>();
            while (rs.next()) {
                var key = new StatementKey(
                        rs.getLong("userid"), rs.getLong("dbid"),
                        rs.getLong("queryid"), rs.getBoolean("toplevel"));

                statements.put(key, new StatementStats(rs.getString("query"),
                        rs.getLong("calls"), rs.getDouble("total_exec_time")));
            }
            try (PreparedStatement info = con.prepareStatement(INFO_QUERY);
                 ResultSet infoRs = info.executeQuery()) {
                infoRs.next();
                return new Snapshot(
                        infoRs.getObject(1, OffsetDateTime.class).toInstant(),
                        infoRs.getObject(2, OffsetDateTime.class).toInstant(),
                        statements);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to read pg_stat_statements", e);
        }
    }
}
