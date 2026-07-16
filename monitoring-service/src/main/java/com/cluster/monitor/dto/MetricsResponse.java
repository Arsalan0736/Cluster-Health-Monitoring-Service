package com.cluster.monitor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetricsResponse {
    private Long averageLatency;
    private Double uptime;
    private Long failedRequests;
}
