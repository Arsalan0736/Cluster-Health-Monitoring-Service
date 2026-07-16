package com.cluster.monitor.service;

import com.cluster.monitor.model.Alert;
import com.cluster.monitor.model.AlertSeverity;
import com.cluster.monitor.model.Node;
import com.cluster.monitor.model.NodeStatus;
import com.cluster.monitor.repository.AlertRepository;
import com.cluster.monitor.repository.NodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class AlertEngineTest {

    private AlertEngine alertEngine;

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private NodeRepository nodeRepository;

    @Mock
    private NotificationEngine notificationEngine;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        alertEngine = new AlertEngine(alertRepository, nodeRepository, notificationEngine);
        
        // Mock save behavior to return the entity passed in (simulating JPA behavior)
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> {
            Alert alert = invocation.getArgument(0);
            if (alert.getId() == null) {
                alert.setId(new java.util.Random().nextLong(1, 1000));
            }
            return alert;
        });
    }

    @Test
    void testProcessHealthCheckResult_SuccessAndNormalLatency() {
        Node node = Node.builder()
                .id(1L)
                .name("Test Service")
                .url("http://test-service")
                .status(NodeStatus.UNKNOWN)
                .latencyThresholdMs(1000L)
                .consecutiveFailuresLimit(3)
                .successCount(0)
                .failureCount(2)
                .build();

        alertEngine.processHealthCheckResult(node, true, 200L, 200);

        assertEquals(NodeStatus.UP, node.getStatus());
        assertEquals(1, node.getSuccessCount());
        assertEquals(0, node.getFailureCount());

        verify(nodeRepository, times(1)).save(node);
        verify(alertRepository, never()).save(any(Alert.class));
    }

    @Test
    void testProcessHealthCheckResult_HighLatencyWarning() {
        Node node = Node.builder()
                .id(1L)
                .name("Slow Service")
                .url("http://slow-service")
                .status(NodeStatus.UP)
                .latencyThresholdMs(1000L)
                .consecutiveFailuresLimit(3)
                .build();

        when(alertRepository.findFirstByNodeIdAndTypeAndResolvedOrderByCreatedAtDesc(1L, "HIGH_LATENCY", false))
                .thenReturn(Optional.empty());

        alertEngine.processHealthCheckResult(node, true, 1200L, 200);

        assertEquals(NodeStatus.WARNING, node.getStatus());

        ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(alertCaptor.capture());
        
        Alert savedAlert = alertCaptor.getValue();
        assertEquals("HIGH_LATENCY", savedAlert.getType());
        assertEquals(AlertSeverity.WARNING, savedAlert.getSeverity());
        assertFalse(savedAlert.getResolved());

        verify(notificationEngine).sendAlertNotification(eq(savedAlert), eq(node));
    }

    @Test
    void testProcessHealthCheckResult_RecoveryFromDown() {
        Node node = Node.builder()
                .id(1L)
                .name("Recovering Service")
                .url("http://recovering-service")
                .status(NodeStatus.DOWN)
                .latencyThresholdMs(1000L)
                .consecutiveFailuresLimit(3)
                .build();

        Alert activeAlert = Alert.builder()
                .id(100L)
                .nodeId(1L)
                .type("NODE_DOWN")
                .severity(AlertSeverity.CRITICAL)
                .resolved(false)
                .build();

        when(alertRepository.findFirstByNodeIdAndTypeAndResolvedOrderByCreatedAtDesc(1L, "NODE_DOWN", false))
                .thenReturn(Optional.of(activeAlert));

        alertEngine.processHealthCheckResult(node, true, 300L, 200);

        assertEquals(NodeStatus.UP, node.getStatus());

        // Verify active alert is resolved
        assertTrue(activeAlert.getResolved());
        assertNotNull(activeAlert.getResolvedAt());
        verify(alertRepository).save(activeAlert);

        // Verify recovery alert is created
        ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository, times(2)).save(alertCaptor.capture());
        
        Alert recoveryAlert = alertCaptor.getAllValues().get(1);
        assertEquals("NODE_RECOVERED", recoveryAlert.getType());
        assertEquals(AlertSeverity.INFO, recoveryAlert.getSeverity());
        assertTrue(recoveryAlert.getResolved());

        verify(notificationEngine).sendRecoveryNotification(any(Alert.class), eq(node));
    }

    @Test
    void testProcessHealthCheckResult_ConsecutiveFailuresTriggersDown() {
        Node node = Node.builder()
                .id(1L)
                .name("Failing Service")
                .url("http://failing-service")
                .status(NodeStatus.UP)
                .latencyThresholdMs(1000L)
                .consecutiveFailuresLimit(3)
                .failureCount(2) // already failed 2 times
                .build();

        when(alertRepository.findFirstByNodeIdAndTypeAndResolvedOrderByCreatedAtDesc(1L, "NODE_DOWN", false))
                .thenReturn(Optional.empty());

        alertEngine.processHealthCheckResult(node, false, 0L, 500);

        assertEquals(NodeStatus.DOWN, node.getStatus());
        assertEquals(3, node.getFailureCount());

        ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(alertCaptor.capture());

        Alert savedAlert = alertCaptor.getValue();
        assertEquals("NODE_DOWN", savedAlert.getType());
        assertEquals(AlertSeverity.CRITICAL, savedAlert.getSeverity());

        verify(notificationEngine).sendAlertNotification(eq(savedAlert), eq(node));
    }

    @Test
    void testCheckHeartbeatTimeouts_TriggersTimeoutAlert() {
        Node node = Node.builder()
                .id(1L)
                .name("Silent Service")
                .url("http://silent-service")
                .status(NodeStatus.UP)
                .heartbeatTimeoutSeconds(10)
                .lastHeartbeat(Instant.now().minusSeconds(15)) // expired
                .maintenanceMode(false)
                .build();

        when(nodeRepository.findAll()).thenReturn(Collections.singletonList(node));
        when(alertRepository.findFirstByNodeIdAndTypeAndResolvedOrderByCreatedAtDesc(1L, "HEARTBEAT_TIMEOUT", false))
                .thenReturn(Optional.empty());

        alertEngine.checkHeartbeatTimeouts();

        assertEquals(NodeStatus.DOWN, node.getStatus());
        verify(nodeRepository).save(node);

        ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(alertCaptor.capture());

        Alert savedAlert = alertCaptor.getValue();
        assertEquals("HEARTBEAT_TIMEOUT", savedAlert.getType());
        assertEquals(AlertSeverity.CRITICAL, savedAlert.getSeverity());
    }
}
