package com.cluster.monitor.service;

import com.cluster.monitor.dto.NodeHealthResponse;
import com.cluster.monitor.dto.NodeRegistrationRequest;
import com.cluster.monitor.dto.NodeResponse;
import com.cluster.monitor.exception.NodeNotFoundException;
import com.cluster.monitor.model.Node;
import com.cluster.monitor.model.NodeStatus;
import com.cluster.monitor.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NodeService {

    private final NodeRepository nodeRepository;

    @Transactional
    public NodeResponse registerNode(NodeRegistrationRequest request) {
        log.info("Registering new node: {} with URL: {}", request.getName(), request.getUrl());
        
        Optional<Node> existingNode = nodeRepository.findByUrl(request.getUrl());
        if (existingNode.isPresent()) {
            throw new IllegalArgumentException("Node with URL " + request.getUrl() + " is already registered.");
        }

        Node node = Node.builder()
                .name(request.getName())
                .url(request.getUrl())
                .environment(request.getEnvironment() != null ? request.getEnvironment() : "production")
                .location(request.getLocation() != null ? request.getLocation() : "local")
                .serviceGroup(request.getServiceGroup() != null ? request.getServiceGroup() : "Default")
                .latencyThresholdMs(request.getLatencyThresholdMs() != null ? request.getLatencyThresholdMs() : 1000L)
                .consecutiveFailuresLimit(request.getConsecutiveFailuresLimit() != null ? request.getConsecutiveFailuresLimit() : 3)
                .heartbeatTimeoutSeconds(request.getHeartbeatTimeoutSeconds() != null ? request.getHeartbeatTimeoutSeconds() : 30)
                .status(NodeStatus.UNKNOWN)
                .uptime(100.0)
                .failureCount(0)
                .successCount(0)
                .maintenanceMode(false)
                .build();

        Node savedNode = nodeRepository.save(node);
        log.info("Node registered successfully with ID: {}", savedNode.getId());
        return convertToResponse(savedNode);
    }

    @Transactional(readOnly = true)
    public List<NodeResponse> getAllNodes(String status, String group) {
        List<Node> nodes;
        if (status != null && group != null) {
            nodes = nodeRepository.findByStatusAndServiceGroup(NodeStatus.valueOf(status.toUpperCase()), group);
        } else if (status != null) {
            nodes = nodeRepository.findByStatus(NodeStatus.valueOf(status.toUpperCase()));
        } else if (group != null) {
            nodes = nodeRepository.findByServiceGroup(group);
        } else {
            nodes = nodeRepository.findAll();
        }

        return nodes.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public NodeResponse getNodeById(Long id) {
        Node node = nodeRepository.findById(id)
                .orElseThrow(() -> new NodeNotFoundException(id));
        return convertToResponse(node);
    }

    @Transactional
    public void deleteNode(Long id) {
        log.info("Removing node with ID: {}", id);
        Node node = nodeRepository.findById(id)
                .orElseThrow(() -> new NodeNotFoundException(id));
        nodeRepository.delete(node);
        log.info("Node removed successfully: {}", node.getName());
    }

    @Transactional(readOnly = true)
    public NodeHealthResponse getNodeHealth(Long id) {
        Node node = nodeRepository.findById(id)
                .orElseThrow(() -> new NodeNotFoundException(id));
        return NodeHealthResponse.builder()
                .status(node.getStatus())
                .responseTime(node.getResponseTime())
                .uptime(node.getUptime())
                .build();
    }

    @Transactional
    public NodeResponse toggleMaintenanceMode(Long id, boolean enable) {
        log.info("Toggling maintenance mode for node ID {}: {}", id, enable);
        Node node = nodeRepository.findById(id)
                .orElseThrow(() -> new NodeNotFoundException(id));
        node.setMaintenanceMode(enable);
        
        // If entering maintenance, we can temporarily reset status to UNKNOWN to avoid triggering alarms
        if (enable) {
            node.setStatus(NodeStatus.UNKNOWN);
        }
        
        Node savedNode = nodeRepository.save(node);
        return convertToResponse(savedNode);
    }

    @Transactional
    public void registerHeartbeat(String url) {
        log.debug("Heartbeat received from URL: {}", url);
        Optional<Node> optionalNode = nodeRepository.findByUrl(url);
        if (optionalNode.isPresent()) {
            Node node = optionalNode.get();
            node.setLastHeartbeat(Instant.now());
            
            // If node was marked DOWN because of Heartbeat Timeout, we can process recovery here or let the engine do it.
            // Let's let the alert engine process it, but update lastHeartbeat now.
            nodeRepository.save(node);
        } else {
            log.warn("Heartbeat received for unregistered URL: {}", url);
        }
    }

    public NodeResponse convertToResponse(Node node) {
        return NodeResponse.builder()
                .id(node.getId())
                .name(node.getName())
                .url(node.getUrl())
                .environment(node.getEnvironment())
                .location(node.getLocation())
                .status(node.getStatus())
                .lastChecked(node.getLastChecked())
                .responseTime(node.getResponseTime())
                .uptime(node.getUptime())
                .failureCount(node.getFailureCount())
                .successCount(node.getSuccessCount())
                .lastHeartbeat(node.getLastHeartbeat())
                .maintenanceMode(node.getMaintenanceMode())
                .serviceGroup(node.getServiceGroup())
                .latencyThresholdMs(node.getLatencyThresholdMs())
                .consecutiveFailuresLimit(node.getConsecutiveFailuresLimit())
                .heartbeatTimeoutSeconds(node.getHeartbeatTimeoutSeconds())
                .build();
    }
}
