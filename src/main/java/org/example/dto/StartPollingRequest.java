package org.example.dto;

import java.util.List;
import java.util.Map;

public record StartPollingRequest(
        Map<String, List<String>> sources,
        String format,
        String mode
) {
}
