package org.assignment.service;

import org.assignment.model.Snapshot;

public class Orchestrator {
    private static final System.Logger LOG = System.getLogger(Orchestrator.class.getName());
    private final StatsReader statsReader;
    private final MonitoringWriter monitoringWriter;
    private final DeltaCalculator deltaCalculator;

    private Snapshot previous;

    public Orchestrator(StatsReader statsReader, MonitoringWriter monitoringWriter, DeltaCalculator deltaCalculator) {
        this.statsReader = statsReader;
        this.monitoringWriter = monitoringWriter;
        this.deltaCalculator = deltaCalculator;
    }
    /**
     * Runs one poll cycle. The first call only records a baseline.
     * The baseline advances only if reading and writing succeed.
     * Not thread-safe.
     */
    public void orchestrate() {
        Snapshot current = statsReader.readStats();
        if (previous != null) {
            var deltas = deltaCalculator.calculateDeltas(previous, current);
            monitoringWriter.write(deltas);
            LOG.log(System.Logger.Level.INFO, "Saved {0} statement deltas", deltas.size());
        }
        previous = current;
    }


}
