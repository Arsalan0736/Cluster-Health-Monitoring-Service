package com.cluster.monitor.service;

import com.cluster.monitor.model.Node;
import com.cluster.monitor.model.NodeStatus;
import com.cluster.monitor.repository.HealthRecordRepository;
import com.cluster.monitor.repository.NodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.concurrent.Executor;

import static org.mockito.Mockito.*;

public class MonitoringEngineTest {

    private MonitoringEngine monitoringEngine;

    @Mock
    private NodeRepository nodeRepository;

    @Mock
    private HealthRecordRepository healthRecordRepository;

    @Mock
    private AlertEngine alertEngine;

    @Mock
    private RestClient restClient;

    private Executor directExecutor = Runnable::run; // Sync executor for unit testing

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        monitoringEngine = new MonitoringEngine(
                nodeRepository,
                healthRecordRepository,
                alertEngine,
                restClient,
                directExecutor
        );
    }

    @Test
    void testTriggerMonitoringCycle_Success() {
        Node node = Node.builder()
                .id(1L)
                .name("Online Service")
                .url("http://online-service")
                .status(NodeStatus.UNKNOWN)
                .maintenanceMode(false)
                .build();

        when(nodeRepository.findAll()).thenReturn(Collections.singletonList(node));

        // Mock RestClient response chain
        RestClient.RequestHeadersUriSpec uriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);
        
        when(restClient.get()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(uriSpec);
        when(uriSpec.retrieve()).thenReturn(responseSpec);

        MonitoringEngine.HealthCheckResponse mockBody = new MonitoringEngine.HealthCheckResponse("UP", 10.0, 20.0, 30.0);
        when(responseSpec.toEntity(MonitoringEngine.HealthCheckResponse.class))
                .thenReturn(ResponseEntity.ok(mockBody));

        monitoringEngine.triggerMonitoringCycle();

        // Verify alert engine called with success = true
        verify(alertEngine).processHealthCheckResult(eq(node), eq(true), anyLong(), eq(200));
        verify(healthRecordRepository).save(any());
    }

    @Test
    void testTriggerMonitoringCycle_Failure() {
        Node node = Node.builder()
                .id(2L)
                .name("Offline Service")
                .url("http://offline-service")
                .status(NodeStatus.UNKNOWN)
                .maintenanceMode(false)
                .build();

        when(nodeRepository.findAll()).thenReturn(Collections.singletonList(node));

        // Mock RestClient response to throw an exception
        RestClient.RequestHeadersUriSpec uriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        when(restClient.get()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(uriSpec);
        when(uriSpec.retrieve()).thenThrow(new RuntimeException("Connection Refused"));

        monitoringEngine.triggerMonitoringCycle();

        // Verify alert engine called with success = false
        verify(alertEngine).processHealthCheckResult(eq(node), eq(false), anyLong(), eq(500));
        verify(healthRecordRepository).save(any());
    }
}
