package com.cluster.monitor.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NodeRegistrationRequest {

    @NotBlank(message = "Node name is required")
    private String name;

    @NotBlank(message = "Node URL is required")
    @Pattern(regexp = "^https?://.+", message = "Must be a valid HTTP/HTTPS URL")
    private String url;

    private String environment;

    private String location;

    private String serviceGroup;

    @Min(value = 100, message = "Latency threshold must be at least 100ms")
    private Long latencyThresholdMs;

    @Min(value = 1, message = "Consecutive failures limit must be at least 1")
    private Integer consecutiveFailuresLimit;

    @Min(value = 5, message = "Heartbeat timeout must be at least 5 seconds")
    private Integer heartbeatTimeoutSeconds;
}
