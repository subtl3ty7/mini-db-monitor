package org.assignment.service;

import org.assignment.model.Delta;

import java.util.List;

public interface MonitoringWriter {
    /** Saves all deltas or none. Throws if saving fails, so the caller can retry. */
    void write(List<Delta> deltas);
}
