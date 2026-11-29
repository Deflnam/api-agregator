package org.example.model;

import java.util.Map;

public record AggregatedRecord(
        String sourceName,
        String requestParams,
        String fetchedAt,
        Map<String, Object> payload
) {
}
