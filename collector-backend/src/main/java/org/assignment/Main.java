package org.assignment;

import org.assignment.adapter.ConnectionProvider;
import org.assignment.adapter.PgMonitoringWriter;
import org.assignment.adapter.PgStatsReader;
import org.assignment.config.AppConfig;
import org.assignment.service.*;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private static final System.Logger LOG = System.getLogger(Main.class.getName());

    static void main() {
        AppConfig appConfig = AppConfig.fromEnv();
        ConnectionProvider connectionProvider = new ConnectionProvider(appConfig);
        StatsReader pgStatsReader = new PgStatsReader(connectionProvider);
        MonitoringWriter pgMonitoringWriter = new PgMonitoringWriter(connectionProvider);
        Orchestrator orchestrator = new Orchestrator(pgStatsReader, pgMonitoringWriter, new DeltaCalculator());
        scheduler.scheduleWithFixedDelay(() -> {
            try {
                orchestrator.orchestrate();
            } catch (Exception e) {
                LOG.log(System.Logger.Level.ERROR, "Poll failed, will retry next cycle", e);
            }
        }, 0, appConfig.pollSeconds(), TimeUnit.SECONDS);
    }

}
