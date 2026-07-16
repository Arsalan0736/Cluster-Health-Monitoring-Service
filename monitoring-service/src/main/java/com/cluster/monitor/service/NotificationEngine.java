package com.cluster.monitor.service;

import com.cluster.monitor.model.Alert;
import com.cluster.monitor.model.Node;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotificationEngine {

    public void sendAlertNotification(Alert alert, Node node) {
        log.error("!!! [ALERT GENERATED] !!! Node: {} ({}) | Type: {} | Severity: {} | Message: {}",
                node.getName(), node.getUrl(), alert.getType(), alert.getSeverity(), alert.getMessage());
        
        // Simulating email dispatch
        log.info("[SIMULATED EMAIL] Sending alert notification email to admin@cluster.local for node: {}", node.getName());
        
        // Simulating Slack Webhook
        log.info("[SIMULATED SLACK] Sending Slack webhook: \"[{}] Node {} is experiencing: {}\"",
                alert.getSeverity(), node.getName(), alert.getMessage());
    }

    public void sendRecoveryNotification(Alert alert, Node node) {
        log.info("### [RECOVERY DETECTED] ### Node: {} ({}) | Resolved Alert: {} | Message: {}",
                node.getName(), node.getUrl(), alert.getType(), alert.getMessage());

        // Simulating email dispatch
        log.info("[SIMULATED EMAIL] Sending recovery email to admin@cluster.local for node: {}", node.getName());

        // Simulating Slack Webhook
        log.info("[SIMULATED SLACK] Sending Slack webhook: \"[RECOVERED] Node {} is now UP. Latency: {}ms\"",
                node.getName(), node.getResponseTime());
    }
}
