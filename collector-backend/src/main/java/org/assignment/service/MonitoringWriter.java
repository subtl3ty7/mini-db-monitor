package org.assignment.service;

import org.assignment.model.Delta;

import java.util.List;

public interface MonitoringWriter {
    void write(List<Delta> deltas);
}
