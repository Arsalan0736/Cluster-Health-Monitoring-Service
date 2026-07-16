package com.cluster.monitor.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "nodes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Node {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String url;

    private String environment;

    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private NodeStatus status = NodeStatus.UNKNOWN;

    private Instant lastChecked;

    private Long responseTime; // in milliseconds

    @Builder.Default
    private Double uptime = 100.0; // percentage of successful checks

    @Builder.Default
    private Integer failureCount = 0; // consecutive failure count

    @Builder.Default
    private Integer successCount = 0; // consecutive success count

    private Instant lastHeartbeat;

    @Column(nullable = false)
    @Builder.Default
    private Boolean maintenanceMode = false;

    private String serviceGroup;

    // Configurable Alert Rules per Node
    @Column(nullable = false)
    @Builder.Default
    private Long latencyThresholdMs = 1000L;

    @Column(nullable = false)
    @Builder.Default
    private Integer consecutiveFailuresLimit = 3;

    @Column(nullable = false)
    @Builder.Default
    private Integer heartbeatTimeoutSeconds = 30;
}
