package com.cluster.monitor.controller;

import com.cluster.monitor.dto.NodeHealthResponse;
import com.cluster.monitor.dto.NodeRegistrationRequest;
import com.cluster.monitor.dto.NodeResponse;
import com.cluster.monitor.service.NodeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/nodes")
@RequiredArgsConstructor
public class NodeController {

    private final NodeService nodeService;

    @PostMapping
    public ResponseEntity<NodeResponse> registerNode(@Valid @RequestBody NodeRegistrationRequest request) {
        NodeResponse response = nodeService.registerNode(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<NodeResponse>> getAllNodes(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String group) {
        List<NodeResponse> nodes = nodeService.getAllNodes(status, group);
        return ResponseEntity.ok(nodes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<NodeResponse> getNodeById(@PathVariable Long id) {
        NodeResponse response = nodeService.getNodeById(id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNode(@PathVariable Long id) {
        nodeService.deleteNode(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/health")
    public ResponseEntity<NodeHealthResponse> getNodeHealth(@PathVariable Long id) {
        NodeHealthResponse response = nodeService.getNodeHealth(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/maintenance")
    public ResponseEntity<NodeResponse> toggleMaintenanceMode(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean enable) {
        NodeResponse response = nodeService.toggleMaintenanceMode(id, enable);
        return ResponseEntity.ok(response);
    }
}
