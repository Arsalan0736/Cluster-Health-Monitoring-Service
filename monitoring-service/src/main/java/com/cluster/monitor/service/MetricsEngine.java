package com.cluster.monitor.service;

import com.cluster.monitor.dto.ClusterHealthResponse;
import com.cluster.monitor.dto.MetricsResponse;
import com.cluster.monitor.dto.NodeResponse;
import com.cluster.monitor.model.HealthRecord;
import com.cluster.monitor.model.Node;
import com.cluster.monitor.model.NodeStatus;
import com.cluster.monitor.repository.AlertRepository;
import com.cluster.monitor.repository.HealthRecordRepository;
import com.cluster.monitor.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MetricsEngine {

    private final NodeRepository nodeRepository;
    private final HealthRecordRepository healthRecordRepository;
    private final AlertRepository alertRepository;
    private final NodeService nodeService;

    @Transactional(readOnly = true)
    public ClusterHealthResponse getClusterHealth() {
        List<Node> allNodes = nodeRepository.findAll();
        int total = allNodes.size();
        int healthy = (int) allNodes.stream().filter(n -> n.getStatus() == NodeStatus.UP).count();
        int failed = (int) allNodes.stream().filter(n -> n.getStatus() == NodeStatus.DOWN).count();
        int warning = (int) allNodes.stream().filter(n -> n.getStatus() == NodeStatus.WARNING).count();

        // Calculate average latency of online nodes (UP, WARNING)
        List<Node> onlineNodes = allNodes.stream()
                .filter(n -> (n.getStatus() == NodeStatus.UP || n.getStatus() == NodeStatus.WARNING) && n.getResponseTime() != null)
                .toList();
        long avgLatency = 0;
        if (!onlineNodes.isEmpty()) {
            double avg = onlineNodes.stream()
                    .mapToLong(Node::getResponseTime)
                    .average()
                    .orElse(0.0);
            avgLatency = Math.round(avg);
        }

        int activeAlerts = alertRepository.findByResolved(false).size();

        return ClusterHealthResponse.builder()
                .totalNodes(total)
                .healthyNodes(healthy)
                .failedNodes(failed)
                .warningNodes(warning)
                .averageLatency(avgLatency)
                .activeAlerts(activeAlerts)
                .build();
    }

    @Transactional(readOnly = true)
    public MetricsResponse getMetrics() {
        Double avgLatencyDouble = healthRecordRepository.getAverageLatencyAllNodes();
        long avgLatency = avgLatencyDouble != null ? Math.round(avgLatencyDouble) : 0L;

        List<Node> allNodes = nodeRepository.findAll();
        double avgUptime = 100.0;
        if (!allNodes.isEmpty()) {
            avgUptime = allNodes.stream()
                    .mapToDouble(Node::getUptime)
                    .average()
                    .orElse(100.0);
            avgUptime = Math.round(avgUptime * 100.0) / 100.0; // round to 2 decimals
        }

        long failedRequests = healthRecordRepository.countFailedRequests();

        return MetricsResponse.builder()
                .averageLatency(avgLatency)
                .uptime(avgUptime)
                .failedRequests(failedRequests)
                .build();
    }

    @Transactional(readOnly = true)
    public List<Long> getHistoricalLatency(Long nodeId, int limit) {
        // Retrieve last N records
        List<HealthRecord> records = healthRecordRepository.findRecentByNodeId(nodeId, limit);
        
        // Reverse them so they are chronological (oldest to newest)
        return records.stream()
                .map(HealthRecord::getLatency)
                .collect(Collectors.collectingAndThen(Collectors.toList(), list -> {
                    java.util.Collections.reverse(list);
                    return list;
                }));
    }

    @Transactional(readOnly = true)
    public List<NodeResponse> getSlowNodes() {
        // Fetch all nodes, filter out UNKNOWN/DOWN, and sort by responseTime desc
        List<Node> nodes = nodeRepository.findAll();
        return nodes.stream()
                .filter(n -> n.getStatus() != NodeStatus.UNKNOWN && n.getStatus() != NodeStatus.DOWN && n.getResponseTime() != null)
                .sorted((n1, n2) -> n2.getResponseTime().compareTo(n1.getResponseTime()))
                .map(nodeService::convertToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getFailureTrend() {
        Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant oneDayAgo = Instant.now().minus(1, ChronoUnit.DAYS);

        List<HealthRecord> recentHourRecords = healthRecordRepository.findByTimestampAfter(oneHourAgo);
        List<HealthRecord> recentDayRecords = healthRecordRepository.findByTimestampAfter(oneDayAgo);

        long failuresLastHour = recentHourRecords.stream()
                .filter(r -> r.getStatus() == NodeStatus.DOWN)
                .count();

        long failuresLastDay = recentDayRecords.stream()
                .filter(r -> r.getStatus() == NodeStatus.DOWN)
                .count();

        return Map.of(
                "failuresLastHour", failuresLastHour,
                "failuresLast24Hours", failuresLastDay,
                "totalChecksLastHour", recentHourRecords.size(),
                "totalChecksLast24Hours", recentDayRecords.size()
        );
    }
}
