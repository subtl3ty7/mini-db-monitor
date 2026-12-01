package org.assignment.service;

import org.assignment.model.Delta;
import org.assignment.model.Snapshot;
import org.assignment.model.StatementKey;
import org.assignment.model.StatementStats;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DeltaCalculator {
    /**
     * Computes what each statement did between two snapshots.
     * New statements, and any statement after a reset, count their current values.
     * Statements with no calls in the interval are omitted.
     */
    public List<Delta> calculateDeltas(Snapshot previous, Snapshot current) {
        List<Delta> deltas = new ArrayList<>();
        for (Map.Entry<StatementKey, StatementStats> statementEntry : current.statements().entrySet()) {
            StatementKey key = statementEntry.getKey();
            StatementStats currentStats = statementEntry.getValue();
            StatementStats previousStats = previous.statements().get(key);

            long calls;
            double totalTime;
            boolean wasReset = !current.statsReset().equals(previous.statsReset());
            if (wasReset || isResetOrNew(previousStats, currentStats)) {
                calls = currentStats.calls();
                totalTime = currentStats.totalExecTimeMs();
            } else {
                calls = currentStats.calls() - previousStats.calls();
                totalTime = currentStats.totalExecTimeMs() - previousStats.totalExecTimeMs();
            }

            if (calls == 0) {
                continue;
            }
            deltas.add(new Delta(key, currentStats.query(), previous.capturedAt(), current.capturedAt(), calls, totalTime));
        }
        return deltas;
    }

    private boolean isResetOrNew(StatementStats previous, StatementStats current) {
        return previous == null || current.calls() < previous.calls()
                || current.totalExecTimeMs() < previous.totalExecTimeMs();
    }
}
