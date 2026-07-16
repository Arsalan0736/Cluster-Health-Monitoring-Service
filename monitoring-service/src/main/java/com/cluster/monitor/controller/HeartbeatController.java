package com.cluster.monitor.controller;

import com.cluster.monitor.dto.HeartbeatRequest;
import com.cluster.monitor.service.NodeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/heartbeat")
@RequiredArgsConstructor
public class HeartbeatController {

    private final NodeService nodeService;

    @PostMapping
    public ResponseEntity<Map<String, String>> receiveHeartbeat(@Valid @RequestBody HeartbeatRequest request) {
        nodeService.registerHeartbeat(request.getUrl());
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Heartbeat registered for url: " + request.getUrl()
        ));
    }
}
