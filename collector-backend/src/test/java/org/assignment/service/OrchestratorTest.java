package org.assignment.service;

import org.assignment.model.Delta;
import org.assignment.model.Snapshot;
import org.assignment.model.StatementKey;
import org.assignment.model.StatementStats;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class OrchestratorTest {
    private static final Instant T0 = Instant.parse("2026-01-01T12:00:00Z");
    private static final Instant RESET = T0.minusSeconds(3600);
    private static final StatementKey KEY = new StatementKey(1, 1, 15, true);

    private final List<List<Delta>> written = new ArrayList<>();

    @Test
    void firstPollWritesNothing() {
        Orchestrator orchestrator = new Orchestrator(
                readerReturning(snapshot(0, 100)), written::add, new DeltaCalculator());

        orchestrator.orchestrate();

        assertTrue(written.isEmpty());
    }

    @Test
    void secondPollWritesTheDifference() {
        Orchestrator orchestrator = new Orchestrator(
                readerReturning(snapshot(0, 100), snapshot(15, 140)),
                written::add, new DeltaCalculator());

        orchestrator.orchestrate();
        orchestrator.orchestrate();

        assertEquals(1, written.size());
        assertInterval(written.get(0), 0, 15, 40);
    }

    @Test
    void failedWriteKeepsTheBaseline() {
        boolean[] failNextWrite = {true};
        MonitoringWriter failsOnce = deltas -> {
            if (failNextWrite[0]) {
                failNextWrite[0] = false;
                throw new IllegalStateException("database unavailable");
            }
            written.add(deltas);
        };
        Orchestrator orchestrator = new Orchestrator(
                readerReturning(snapshot(0, 100), snapshot(15, 140), snapshot(30, 190)),
                failsOnce, new DeltaCalculator());

        orchestrator.orchestrate();
        assertThrows(IllegalStateException.class, orchestrator::orchestrate);
        orchestrator.orchestrate();

        assertEquals(1, written.size());
        assertInterval(written.get(0), 0, 30, 90);
    }

    @Test
    void failedReadKeepsTheBaseline() {
        Queue<Snapshot> snapshots = new ArrayDeque<>(List.of(snapshot(0, 100), snapshot(30, 190)));
        int[] reads = {0};
        StatsReader failsOnSecondRead = () -> {
            if (++reads[0] == 2) {
                throw new IllegalStateException("connection lost");
            }
            return snapshots.remove();
        };
        Orchestrator orchestrator = new Orchestrator(failsOnSecondRead, written::add, new DeltaCalculator());

        orchestrator.orchestrate();
        assertThrows(IllegalStateException.class, orchestrator::orchestrate);
        orchestrator.orchestrate();

        assertEquals(1, written.size());
        assertInterval(written.get(0), 0, 30, 90);
    }

    private static StatsReader readerReturning(Snapshot... snapshots) {
        Queue<Snapshot> queue = new ArrayDeque<>(Arrays.asList(snapshots));
        return queue::remove;
    }

    private static Snapshot snapshot(int secondsAfterStart, long calls) {
        return new Snapshot(T0.plusSeconds(secondsAfterStart), RESET,
                Map.of(KEY, new StatementStats("select 1", calls, calls * 10.0)));
    }

    private static void assertInterval(List<Delta> deltas, int startSeconds, int endSeconds, long calls) {
        assertEquals(1, deltas.size());
        Delta delta = deltas.get(0);
        assertEquals(T0.plusSeconds(startSeconds), delta.intervalStart());
        assertEquals(T0.plusSeconds(endSeconds), delta.intervalEnd());
        assertEquals(calls, delta.calls());
    }
}
