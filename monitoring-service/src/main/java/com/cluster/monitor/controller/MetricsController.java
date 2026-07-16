package com.cluster.monitor.controller;

import com.cluster.monitor.dto.MetricsResponse;
import com.cluster.monitor.service.MetricsEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class MetricsController {

    private final MetricsEngine metricsEngine;

    @GetMapping("/metrics")
    public ResponseEntity<MetricsResponse> getMetrics() {
        MetricsResponse response = metricsEngine.getMetrics();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/nodes/{id}/history")
    public ResponseEntity<List<Long>> getHistoricalLatency(
            @PathVariable Long id,
            @RequestParam(defaultValue = "10") int limit) {
        List<Long> history = metricsEngine.getHistoricalLatency(id, limit);
        return ResponseEntity.ok(history);
    }
}
