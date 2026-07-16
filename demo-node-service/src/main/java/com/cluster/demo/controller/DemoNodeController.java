package com.cluster.demo.controller;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

@RestController
@Slf4j
public class DemoNodeController {

    private final AtomicReference<String> status = new AtomicReference<>("UP");
    private final AtomicLong latencyMs = new AtomicLong(0);
    private final AtomicReference<Double> customCpu = new AtomicReference<>(null);
    private final AtomicReference<Double> customMemory = new AtomicReference<>(null);
    private final AtomicReference<Double> customDisk = new AtomicReference<>(null);
    private final AtomicBoolean heartbeatEnabled = new AtomicBoolean(true);

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getHealth() {
        long delay = latencyMs.get();
        if (delay > 0) {
            log.info("Simulating request latency: {}ms", delay);
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        double cpu = customCpu.get() != null ? customCpu.get() : Math.round(ThreadLocalRandom.current().nextDouble(10, 60) * 10.0) / 10.0;
        double memory = customMemory.get() != null ? customMemory.get() : Math.round(ThreadLocalRandom.current().nextDouble(30, 80) * 10.0) / 10.0;
        double disk = customDisk.get() != null ? customDisk.get() : Math.round(ThreadLocalRandom.current().nextDouble(20, 70) * 10.0) / 10.0;
        String currentStatus = status.get();

        Map<String, Object> body = new HashMap<>();
        body.put("status", currentStatus);
        body.put("cpu", cpu);
        body.put("memory", memory);
        body.put("disk", disk);

        if ("DOWN".equalsIgnoreCase(currentStatus)) {
            log.warn("Node health check returning DOWN state (500 Internal Server Error)");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }

        return ResponseEntity.ok(body);
    }

    @PostMapping("/control")
    public ResponseEntity<Map<String, Object>> updateControlSettings(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long latency,
            @RequestParam(required = false) Double cpu,
            @RequestParam(required = false) Double memory,
            @RequestParam(required = false) Double disk,
            @RequestParam(required = false) Boolean heartbeat) {

        if (status != null) {
            this.status.set(status.toUpperCase());
            log.info("Node status updated to: {}", status.toUpperCase());
        }
        if (latency != null) {
            this.latencyMs.set(latency);
            log.info("Node latency updated to: {}ms", latency);
        }
        if (cpu != null) {
            this.customCpu.set(cpu);
        }
        if (memory != null) {
            this.customMemory.set(memory);
        }
        if (disk != null) {
            this.customDisk.set(disk);
        }
        if (heartbeat != null) {
            this.heartbeatEnabled.set(heartbeat);
            log.info("Node heartbeat enabled state updated to: {}", heartbeat);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("status", this.status.get());
        response.put("latencyMs", this.latencyMs.get());
        response.put("cpu", this.customCpu.get());
        response.put("memory", this.customMemory.get());
        response.put("disk", this.customDisk.get());
        response.put("heartbeatEnabled", this.heartbeatEnabled.get());

        return ResponseEntity.ok(response);
    }

    public boolean isHeartbeatEnabled() {
        return this.heartbeatEnabled.get();
    }
}
