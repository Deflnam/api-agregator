package org.example.controller;

import org.example.dto.PollingStatusResponse;
import org.example.dto.StartPollingRequest;
import org.example.service.AggregatorService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/polling")
public class PollingController {
    private final AggregatorService service;

    public PollingController(AggregatorService service) {
        this.service = service;
    }

    @PostMapping("/start")
    public Map<String, String> start(@RequestBody(required = false) StartPollingRequest request) {
        service.startPolling(request);
        return Map.of("status", "started");
    }

    @PostMapping("/stop")
    public Map<String, String> stop() {
        service.stopPolling();
        return Map.of("status", "stopped");
    }

    @GetMapping("/status")
    public PollingStatusResponse status() {
        return service.getStatus();
    }
}
