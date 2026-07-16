package com.cluster.monitor.dto;

import com.cluster.monitor.model.NodeStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NodeHealthResponse {
    private NodeStatus status;
    private Long responseTime;
    private Double uptime;
}
