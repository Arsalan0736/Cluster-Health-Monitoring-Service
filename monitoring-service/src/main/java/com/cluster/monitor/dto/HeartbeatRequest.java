package com.cluster.monitor.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HeartbeatRequest {
    
    @NotBlank(message = "Node URL is required for heartbeat")
    private String url;
}
