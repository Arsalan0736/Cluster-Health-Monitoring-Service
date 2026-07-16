package com.cluster.monitor.service;

import com.cluster.monitor.model.HealthRecord;
import com.cluster.monitor.model.Node;
import com.cluster.monitor.model.NodeStatus;
import com.cluster.monitor.repository.HealthRecordRepository;
import com.cluster.monitor.repository.NodeRepository;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
@Slf4j
public class MonitoringEngine {

    private final NodeRepository nodeRepository;
    private final HealthRecordRepository healthRecordRepository;
    private final AlertEngine alertEngine;
    private final RestClient restClient;
    private final Executor monitoringTaskExecutor;

    public MonitoringEngine(
            NodeRepository nodeRepository,
            HealthRecordRepository healthRecordRepository,
            AlertEngine alertEngine,
            RestClient restClient,
            @Qualifier("monitoringTaskExecutor") Executor monitoringTaskExecutor) {
        this.nodeRepository = nodeRepository;
        this.healthRecordRepository = healthRecordRepository;
        this.alertEngine = alertEngine;
        this.restClient = restClient;
        this.monitoringTaskExecutor = monitoringTaskExecutor;
    }

    public void triggerMonitoringCycle() {
        log.info("Starting monitoring cycle...");
        List<Node> nodes = nodeRepository.findAll();

        if (nodes.isEmpty()) {
            log.info("No nodes registered for monitoring.");
            return;
        }

        List<CompletableFuture<Void>> futures = nodes.stream()
                .map(node -> CompletableFuture.runAsync(() -> checkNodeHealth(node), monitoringTaskExecutor))
                .toList();

        // Wait for all checks to complete (block until all threads finish this 10-second cycle)
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        log.info("Monitoring cycle completed.");
    }

    private void checkNodeHealth(Node node) {
        if (node.getMaintenanceMode()) {
            log.debug("Skipping node {} health check because it is in maintenance mode.", node.getName());
            return;
        }

        String healthUrl = node.getUrl() + "/health";
        log.debug("Checking health of node: {} at url: {}", node.getName(), healthUrl);

        long startTime = System.currentTimeMillis();
        boolean success = false;
        long latency = 0;
        int statusCode = 0;
        Double cpu = null;
        Double memory = null;
        Double disk = null;

        try {
            ResponseEntity<HealthCheckResponse> response = restClient.get()
                    .uri(healthUrl)
                    .retrieve()
                    .toEntity(HealthCheckResponse.class);

            latency = System.currentTimeMillis() - startTime;
            statusCode = response.getStatusCode().value();

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                HealthCheckResponse body = response.getBody();
                cpu = body.getCpu();
                memory = body.getMemory();
                disk = body.getDisk();
                
                // The service response can tell us if it's healthy internally
                if ("UP".equalsIgnoreCase(body.getStatus())) {
                    success = true;
                } else if ("WARNING".equalsIgnoreCase(body.getStatus())) {
                    success = true; // Still reachable but in Warning state
                }
            }
        } catch (Exception e) {
            latency = System.currentTimeMillis() - startTime;
            log.warn("Health check failed for node {}: {}", node.getName(), e.getMessage());
            statusCode = 500; // Simulated server error or connection failure
        }

        // 1. Process alerting logic and update node status
        alertEngine.processHealthCheckResult(node, success, latency, statusCode);

        // 2. Fetch updated node details to capture its newly calculated status
        NodeStatus currentStatus = node.getStatus();

        // 3. Store history record
        HealthRecord record = HealthRecord.builder()
                .nodeId(node.getId())
                .timestamp(Instant.now())
                .status(currentStatus)
                .latency(latency)
                .statusCode(statusCode)
                .cpuUsage(cpu)
                .memoryUsage(memory)
                .diskUsage(disk)
                .build();
        healthRecordRepository.save(record);

        // 4. Update node performance stats (uptime, latency, etc.)
        updateUptimeAndStats(node);
    }

    private void updateUptimeAndStats(Node node) {
        try {
            long totalChecks = healthRecordRepository.countByNodeId(node.getId());
            long healthyChecks = healthRecordRepository.countHealthyRecordsByNodeId(node.getId());

            if (totalChecks > 0) {
                double uptimePercent = ((double) healthyChecks / totalChecks) * 100.0;
                node.setUptime(Math.round(uptimePercent * 100.0) / 100.0); // round to 2 decimals
            }

            node.setLastChecked(Instant.now());
            
            // Average response time calculation
            Double avgLatency = healthRecordRepository.getAverageLatencyByNodeId(node.getId());
            if (avgLatency != null) {
                node.setResponseTime(avgLatency.longValue());
            }

            nodeRepository.save(node);
        } catch (Exception e) {
            log.error("Failed to update uptime stats for node {}: {}", node.getName(), e.getMessage());
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HealthCheckResponse {
        private String status;
        private Double cpu;
        private Double memory;
        private Double disk;
    }
}
