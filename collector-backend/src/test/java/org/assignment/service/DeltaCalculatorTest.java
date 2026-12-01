package org.assignment.service;

import org.assignment.model.Delta;
import org.assignment.model.Snapshot;
import org.assignment.model.StatementKey;
import org.assignment.model.StatementStats;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DeltaCalculatorTest {
    private static final Instant START = Instant.parse("2026-01-01T12:00:00Z");
    private static final Instant END = START.plusSeconds(15);
    private static final Instant OLD_RESET = START.minusSeconds(3600);
    private static final Instant NEW_RESET = START.plusSeconds(5);

    private static final StatementKey KEY = new StatementKey(1, 1, 15, true);
    private static final StatementKey OTHER_KEY = new StatementKey(1, 1, 16, true);

    private final DeltaCalculator calculator = new DeltaCalculator();

    @Test
    void normalIntervalRecordsTheDifference() {
        var previous = previous(Map.of(KEY, stats(1000, 5000)));
        var current = current(OLD_RESET, Map.of(KEY, stats(1040, 5600)));

        Delta delta = single(calculator.calculateDeltas(previous, current));

        assertEquals(KEY, delta.key());
        assertEquals("select 1", delta.query());
        assertEquals(START, delta.intervalStart());
        assertEquals(END, delta.intervalEnd());
        assertDelta(delta, 40, 600);
    }

    @Test
    void newStatementIsRecordedWithItsFullValues() {
        var previous = previous(Map.of(KEY, stats(2, 40)));
        var current = current(OLD_RESET, Map.of(
                KEY, stats(5, 100),
                OTHER_KEY, stats(10, 250)));

        List<Delta> deltas = calculator.calculateDeltas(previous, current);

        assertEquals(2, deltas.size());
        assertDelta(deltaFor(deltas, KEY), 3, 60);
        assertDelta(deltaFor(deltas, OTHER_KEY), 10, 250);
    }

    @Test
    void lowerCallCountIsTreatedAsReset() {
        var previous = previous(Map.of(KEY, stats(1040, 5600)));
        var current = current(OLD_RESET, Map.of(KEY, stats(12, 6000)));

        assertDelta(single(calculator.calculateDeltas(previous, current)), 12, 6000);
    }

    @Test
    void lowerTotalTimeIsTreatedAsReset() {
        var previous = previous(Map.of(KEY, stats(10, 5000)));
        var current = current(OLD_RESET, Map.of(KEY, stats(12, 30)));

        assertDelta(single(calculator.calculateDeltas(previous, current)), 12, 30);
    }

    @Test
    void changedStatsResetCountsCurrentValuesEvenIfCountersWentUp() {
        var previous = previous(Map.of(KEY, stats(130, 1300)));
        var current = current(NEW_RESET, Map.of(KEY, stats(140, 1400)));

        assertDelta(single(calculator.calculateDeltas(previous, current)), 140, 1400);
    }

    @Test
    void unchangedStatementProducesNoDelta() {
        var previous = previous(Map.of(KEY, stats(100, 500)));
        var current = current(OLD_RESET, Map.of(KEY, stats(100, 500)));

        assertTrue(calculator.calculateDeltas(previous, current).isEmpty());
    }

    @Test
    void statementMissingFromCurrentProducesNoDelta() {
        var previous = previous(Map.of(KEY, stats(100, 500)));
        var current = current(OLD_RESET, Map.of());

        assertTrue(calculator.calculateDeltas(previous, current).isEmpty());
    }

    @Test
    void sameQueryIdForDifferentUsersIsTrackedSeparately() {
        var otherUser = new StatementKey(2, 1, 15, true);
        var previous = previous(Map.of(
                KEY, stats(100, 1000),
                otherUser, stats(5, 50)));
        var current = current(OLD_RESET, Map.of(
                KEY, stats(110, 1100),
                otherUser, stats(8, 90)));

        List<Delta> deltas = calculator.calculateDeltas(previous, current);

        assertEquals(2, deltas.size());
        assertDelta(deltaFor(deltas, KEY), 10, 100);
        assertDelta(deltaFor(deltas, otherUser), 3, 40);
    }

    private static Snapshot previous(Map<StatementKey, StatementStats> statements) {
        return new Snapshot(START, OLD_RESET, statements);
    }

    private static Snapshot current(Instant statsReset, Map<StatementKey, StatementStats> statements) {
        return new Snapshot(END, statsReset, statements);
    }

    private static StatementStats stats(long calls, double totalExecTimeMs) {
        return new StatementStats("select 1", calls, totalExecTimeMs);
    }

    private static Delta single(List<Delta> deltas) {
        assertEquals(1, deltas.size());
        return deltas.get(0);
    }

    private static Delta deltaFor(List<Delta> deltas, StatementKey key) {
        return deltas.stream()
                .filter(delta -> delta.key().equals(key))
                .findFirst()
                .orElseThrow();
    }

    private static void assertDelta(Delta delta, long calls, double totalExecTimeMs) {
        assertEquals(calls, delta.calls());
        assertEquals(totalExecTimeMs, delta.totalExecTimeMs(), 0.001);
    }

}
