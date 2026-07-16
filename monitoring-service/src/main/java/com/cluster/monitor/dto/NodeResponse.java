package com.cluster.monitor.dto;

import com.cluster.monitor.model.NodeStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NodeResponse {
    private Long id;
    private String name;
    private String url;
    private String environment;
    private String location;
    private NodeStatus status;
    private Instant lastChecked;
    private Long responseTime;
    private Double uptime;
    private Integer failureCount;
    private Integer successCount;
    private Instant lastHeartbeat;
    private Boolean maintenanceMode;
    private String serviceGroup;
    private Long latencyThresholdMs;
    private Integer consecutiveFailuresLimit;
    private Integer heartbeatTimeoutSeconds;
}
