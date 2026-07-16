package com.cluster.monitor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClusterHealthResponse {
    private Integer totalNodes;
    private Integer healthyNodes; // Nodes in UP status
    private Integer failedNodes;  // Nodes in DOWN status
    private Integer warningNodes; // Nodes in WARNING status
    private Long averageLatency;  // Average response time in ms across all online nodes
    private Integer activeAlerts; // Total unresolved alerts
}
