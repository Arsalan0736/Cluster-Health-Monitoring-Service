package com.cluster.monitor.scheduler;

import com.cluster.monitor.service.AlertEngine;
import com.cluster.monitor.service.MonitoringEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MonitoringScheduler {

    private final MonitoringEngine monitoringEngine;
    private final AlertEngine alertEngine;

    // Run active HTTP health checks every 10 seconds
    @Scheduled(fixedDelay = 10000)
    public void runHealthChecks() {
        log.info("Scheduled task: triggering health checks...");
        try {
            monitoringEngine.triggerMonitoringCycle();
        } catch (Exception e) {
            log.error("Error occurred in scheduled monitoring cycle", e);
        }
    }

    // Run passive heartbeat validation checks every 10 seconds
    @Scheduled(fixedDelay = 10000)
    public void runHeartbeatChecks() {
        log.info("Scheduled task: running heartbeat timeout validation...");
        try {
            alertEngine.checkHeartbeatTimeouts();
        } catch (Exception e) {
            log.error("Error occurred in scheduled heartbeat validation", e);
        }
    }
}
