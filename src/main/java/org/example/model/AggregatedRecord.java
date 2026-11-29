package org.example.model;

import java.util.Map;

public record AggregatedRecord(
        String sourceName,
        String requestParams,
        String fetchedAt,
        Map<String, Object> payload
) {
    @Override
    public String toString() {
        return sourceName + " | " + requestParams + " | " + fetchedAt + " | " + payload;
    }
}
