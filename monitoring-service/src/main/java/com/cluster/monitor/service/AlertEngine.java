package com.cluster.monitor.service;

import com.cluster.monitor.model.Alert;
import com.cluster.monitor.model.AlertSeverity;
import com.cluster.monitor.model.Node;
import com.cluster.monitor.model.NodeStatus;
import com.cluster.monitor.repository.AlertRepository;
import com.cluster.monitor.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertEngine {

    private final AlertRepository alertRepository;
    private final NodeRepository nodeRepository;
    private final NotificationEngine notificationEngine;

    @Transactional
    public void processHealthCheckResult(Node node, boolean success, long latency, Integer statusCode) {
        if (node.getMaintenanceMode()) {
            log.info("Node {} is in maintenance mode. Skipping alert calculations.", node.getName());
            return;
        }

        NodeStatus oldStatus = node.getStatus();

        if (success) {
            node.setSuccessCount(node.getSuccessCount() + 1);
            node.setFailureCount(0); // Reset consecutive failures on success

            // Check Latency Rules
            if (latency > node.getLatencyThresholdMs()) {
                node.setStatus(NodeStatus.WARNING);
                triggerAlert(node, "HIGH_LATENCY", AlertSeverity.WARNING,
                        "Latency threshold exceeded: " + latency + "ms (Limit: " + node.getLatencyThresholdMs() + "ms)");
                // Resolve connection issues if any were active
                resolveAlert(node, "NODE_DOWN");
            } else {
                node.setStatus(NodeStatus.UP);
                // Latency is back to normal, resolve latency warning
                resolveAlert(node, "HIGH_LATENCY");
                resolveAlert(node, "NODE_DOWN");
            }

            // Detect recovery if it was previously DOWN or WARNING, and now UP
            if ((oldStatus == NodeStatus.DOWN || oldStatus == NodeStatus.WARNING) && node.getStatus() == NodeStatus.UP) {
                triggerRecoveryAlert(node, "NODE_RECOVERED", "Node recovered and is now stable. Latency: " + latency + "ms");
            }

        } else {
            // Failure path
            node.setFailureCount(node.getFailureCount() + 1);
            node.setSuccessCount(0); // Reset success count

            log.warn("Consecutive failures for node {}: {} (Limit: {})",
                    node.getName(), node.getFailureCount(), node.getConsecutiveFailuresLimit());

            if (node.getFailureCount() >= node.getConsecutiveFailuresLimit()) {
                node.setStatus(NodeStatus.DOWN);
                triggerAlert(node, "NODE_DOWN", AlertSeverity.CRITICAL,
                        "Node failed health check " + node.getFailureCount() + " consecutive times. Status Code: " + statusCode);
                // If the node is down, resolve any warning latency alert to avoid alert duplication
                resolveAlert(node, "HIGH_LATENCY");
            }
        }

        nodeRepository.save(node);
    }

    @Transactional
    public void checkHeartbeatTimeouts() {
        log.debug("Checking heartbeat timeouts...");
        List<Node> nodes = nodeRepository.findAll();
        Instant now = Instant.now();

        for (Node node : nodes) {
            if (node.getMaintenanceMode() || node.getLastHeartbeat() == null) {
                continue;
            }

            long elapsedSeconds = now.getEpochSecond() - node.getLastHeartbeat().getEpochSecond();
            if (elapsedSeconds > node.getHeartbeatTimeoutSeconds()) {
                NodeStatus oldStatus = node.getStatus();
                if (node.getStatus() != NodeStatus.DOWN) {
                    log.warn("Heartbeat timeout detected for node: {}. Elapsed seconds: {} (Limit: {})",
                            node.getName(), elapsedSeconds, node.getHeartbeatTimeoutSeconds());

                    node.setStatus(NodeStatus.DOWN);
                    node.setFailureCount(node.getFailureCount() + 1);
                    nodeRepository.save(node);

                    triggerAlert(node, "HEARTBEAT_TIMEOUT", AlertSeverity.CRITICAL,
                            "Missing heartbeat. Last received: " + elapsedSeconds + " seconds ago (Limit: " + node.getHeartbeatTimeoutSeconds() + "s)");
                    
                    // Resolve latency warning if active since it's now DOWN
                    resolveAlert(node, "HIGH_LATENCY");
                }
            } else {
                // Heartbeat is healthy. If it was down because of HEARTBEAT_TIMEOUT, resolve it!
                Optional<Alert> activeTimeoutAlert = alertRepository
                        .findFirstByNodeIdAndTypeAndResolvedOrderByCreatedAtDesc(node.getId(), "HEARTBEAT_TIMEOUT", false);
                
                if (activeTimeoutAlert.isPresent()) {
                    resolveAlert(node, "HEARTBEAT_TIMEOUT");
                    
                    // Recover status
                    if (node.getStatus() == NodeStatus.DOWN) {
                        node.setStatus(NodeStatus.UP);
                        node.setFailureCount(0);
                        nodeRepository.save(node);
                        triggerRecoveryAlert(node, "HEARTBEAT_RECOVERED", "Heartbeat received, node recovered.");
                    }
                }
            }
        }
    }

    private void triggerAlert(Node node, String type, AlertSeverity severity, String message) {
        Optional<Alert> existingAlert = alertRepository
                .findFirstByNodeIdAndTypeAndResolvedOrderByCreatedAtDesc(node.getId(), type, false);

        if (existingAlert.isEmpty()) {
            Alert alert = Alert.builder()
                    .nodeId(node.getId())
                    .type(type)
                    .severity(severity)
                    .message(message)
                    .createdAt(Instant.now())
                    .resolved(false)
                    .build();

            Alert savedAlert = alertRepository.save(alert);
            notificationEngine.sendAlertNotification(savedAlert, node);
        }
    }

    private void resolveAlert(Node node, String type) {
        Optional<Alert> existingAlert = alertRepository
                .findFirstByNodeIdAndTypeAndResolvedOrderByCreatedAtDesc(node.getId(), type, false);

        if (existingAlert.isPresent()) {
            Alert alert = existingAlert.get();
            alert.setResolved(true);
            alert.setResolvedAt(Instant.now());
            alertRepository.save(alert);
            log.info("Resolved alert ID {} ({}) for node: {}", alert.getId(), type, node.getName());
        }
    }

    private void triggerRecoveryAlert(Node node, String type, String message) {
        Alert alert = Alert.builder()
                .nodeId(node.getId())
                .type(type)
                .severity(AlertSeverity.INFO)
                .message(message)
                .createdAt(Instant.now())
                .resolved(true)
                .resolvedAt(Instant.now())
                .build();

        alertRepository.save(alert);
        notificationEngine.sendRecoveryNotification(alert, node);
    }
}
