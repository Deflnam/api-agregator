package org.example.dto;

import java.util.List;
import java.util.Map;

public record PollingStatusResponse(
        boolean running,
        Map<String, List<String>> activeSources,
        int maxConcurrentTasks,
        long intervalSeconds
) {
}
