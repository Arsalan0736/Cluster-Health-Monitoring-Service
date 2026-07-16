package com.cluster.demo.scheduler;

import com.cluster.demo.controller.DemoNodeController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class HeartbeatSender {

    private final DemoNodeController demoNodeController;
    private final RestClient restClient = RestClient.builder().build();

    @Value("${node.name:Demo Node}")
    private String nodeName;

    @Value("${node.url:http://localhost:8081}")
    private String nodeUrl;

    @Value("${node.environment:dev}")
    private String nodeEnvironment;

    @Value("${node.location:local}")
    private String nodeLocation;

    @Value("${node.group:Demo}")
    private String nodeGroup;

    @Value("${monitor.url:http://localhost:8080}")
    private String monitorUrl;

    private volatile boolean registered = false;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        log.info("Application ready. Initiating self-registration with monitor: {}", monitorUrl);
        registerWithMonitor();
    }

    @Scheduled(fixedDelay = 15000)
    public void sendHeartbeatCycle() {
        if (!registered) {
            log.info("Not yet registered. Attempting registration...");
            registerWithMonitor();
            return;
        }

        if (!demoNodeController.isHeartbeatEnabled()) {
            log.info("Heartbeat is disabled via controller. Skipping heartbeat transmission.");
            return;
        }

        log.debug("Sending heartbeat to: {}", monitorUrl);
        try {
            Map<String, String> request = new HashMap<>();
            request.put("url", nodeUrl);

            restClient.post()
                    .uri(monitorUrl + "/heartbeat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
            
            log.debug("Heartbeat successfully sent.");
        } catch (Exception e) {
            log.error("Failed to send heartbeat to monitor: {}", e.getMessage());
            // We do not set registered = false here because network hiccups happen. We just log it.
        }
    }

    private synchronized void registerWithMonitor() {
        try {
            Map<String, Object> registrationRequest = new HashMap<>();
            registrationRequest.put("name", nodeName);
            registrationRequest.put("url", nodeUrl);
            registrationRequest.put("environment", nodeEnvironment);
            registrationRequest.put("location", nodeLocation);
            registrationRequest.put("serviceGroup", nodeGroup);

            // Set some default rules for the demo
            registrationRequest.put("latencyThresholdMs", 1000L);
            registrationRequest.put("consecutiveFailuresLimit", 3);
            registrationRequest.put("heartbeatTimeoutSeconds", 30);

            restClient.post()
                    .uri(monitorUrl + "/nodes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(registrationRequest)
                    .retrieve()
                    .toBodilessEntity();

            registered = true;
            log.info("Self-registration successful! Registered node: '{}' at url: '{}'", nodeName, nodeUrl);
        } catch (Exception e) {
            // It could be that the monitor is not up yet, or the node has already been registered.
            if (e.getMessage() != null && e.getMessage().contains("already registered")) {
                registered = true;
                log.info("Node '{}' was already registered in the monitor. Continuing.", nodeName);
            } else {
                log.warn("Unable to register node '{}' with monitor: {}. Will retry. Error: {}", 
                        nodeName, monitorUrl, e.getMessage());
            }
        }
    }
}
