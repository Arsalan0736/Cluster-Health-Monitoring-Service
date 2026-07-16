package com.cluster.monitor.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "alerts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long nodeId;

    @Column(nullable = false)
    private String type; // e.g., NODE_DOWN, HIGH_LATENCY, HEARTBEAT_TIMEOUT

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertSeverity severity;

    @Column(nullable = false)
    private String message;

    @Column(nullable = false)
    private Instant createdAt;

    @Builder.Default
    private Boolean resolved = false;

    private Instant resolvedAt;
}
