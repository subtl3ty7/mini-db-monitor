package org.assignment.adapter;

import org.assignment.model.Delta;
import org.assignment.model.StatementKey;
import org.assignment.service.MonitoringWriter;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.ZoneOffset;
import java.util.List;

public class PgMonitoringWriter implements MonitoringWriter {
    private static final String UPSERT_STATEMENT = """
            INSERT /* db-monitor */ INTO monitoring.statements (user_id, db_id, query_id, top_level, query)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (user_id, db_id, query_id, top_level)
            DO UPDATE SET query = excluded.query
            RETURNING id
            """; // DO UPDATE rather than DO NOTHING, so returning yields the id for existing rows too.
    private static final String INSERT_INTERVAL = """
            INSERT /* db-monitor */ INTO monitoring.statement_intervals
                (statement_id, interval_start, interval_end, calls, total_exec_time_ms)
            VALUES (?, ? ,? ,? ,?)
            ON CONFLICT (statement_id, interval_start) DO NOTHING
            """;

    private final ConnectionProvider connectionProvider;

    public PgMonitoringWriter(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public void write(List<Delta> deltas) {
        if (deltas.isEmpty()) {
            return;
        }

        try (Connection con = connectionProvider.openConnection()) {
            con.setAutoCommit(false);
            try {
                insertAll(con, deltas);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to write monitoring data");
        }
    }

    private void insertAll(Connection con, List<Delta> deltas) throws SQLException {
        try (PreparedStatement upsert = con.prepareStatement(UPSERT_STATEMENT);
            PreparedStatement insert = con.prepareStatement(INSERT_INTERVAL)) {
            for (Delta delta: deltas) {
                insert.setLong(1, upsertStatement(upsert, delta));
                insert.setObject(2, delta.intervalStart().atOffset(ZoneOffset.UTC));
                insert.setObject(3, delta.intervalEnd().atOffset(ZoneOffset.UTC));
                insert.setLong(4, delta.calls());
                insert.setDouble(5, delta.totalExecTimeMs());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private long upsertStatement(PreparedStatement upsert, Delta delta) throws SQLException {
        StatementKey key = delta.key();
        upsert.setLong(1, key.userId());
        upsert.setLong(2, key.dbId());
        upsert.setLong(3, key.queryId());
        upsert.setBoolean(4, key.topLevel());
        upsert.setString(5, delta.query());
        try (ResultSet rs = upsert.executeQuery()) {
            rs.next();
            return rs.getLong("id");
        }
    }
}
