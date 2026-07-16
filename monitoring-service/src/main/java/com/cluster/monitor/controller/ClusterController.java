package com.cluster.monitor.controller;

import com.cluster.monitor.dto.ClusterHealthResponse;
import com.cluster.monitor.dto.NodeResponse;
import com.cluster.monitor.service.MetricsEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ClusterController {

    private final MetricsEngine metricsEngine;

    @GetMapping("/cluster/health")
    public ResponseEntity<ClusterHealthResponse> getClusterHealth() {
        ClusterHealthResponse response = metricsEngine.getClusterHealth();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/reports/slow")
    public ResponseEntity<List<NodeResponse>> getSlowNodes() {
        List<NodeResponse> slowNodes = metricsEngine.getSlowNodes();
        return ResponseEntity.ok(slowNodes);
    }

    @GetMapping("/reports/trends")
    public ResponseEntity<Map<String, Object>> getFailureTrends() {
        Map<String, Object> trends = metricsEngine.getFailureTrend();
        return ResponseEntity.ok(trends);
    }
}
