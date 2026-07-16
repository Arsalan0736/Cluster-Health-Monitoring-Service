package com.cluster.monitor.controller;

import com.cluster.monitor.model.Alert;
import com.cluster.monitor.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertRepository alertRepository;

    @GetMapping
    public ResponseEntity<List<Alert>> getAlerts(@RequestParam(required = false) Boolean resolved) {
        List<Alert> alerts;
        if (resolved != null) {
            alerts = alertRepository.findByResolved(resolved);
        } else {
            alerts = alertRepository.findAll();
        }
        return ResponseEntity.ok(alerts);
    }
}
