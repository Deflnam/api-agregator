package org.example.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.http.ApiHttpClient;
import org.example.model.AggregatedRecord;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class CurrencySource implements ApiSource {
    private final ApiHttpClient httpClient;
    private final ObjectMapper mapper;

    public CurrencySource(ApiHttpClient httpClient, ObjectMapper mapper) {
        this.httpClient = httpClient;
        this.mapper = mapper;
    }

    @Override
    public String getName() {
        return "currency";
    }

    @Override
    public AggregatedRecord fetch(String params) throws IOException, InterruptedException {
        String[] parts = params.split(";");
        String from = parts.length > 0 && !parts[0].isBlank() ? parts[0] : "USD";
        String to = parts.length > 1 && !parts[1].isBlank() ? parts[1] : "EUR";

        String url = "https://api.frankfurter.dev/v1/latest?base=" + from + "&symbols=" + to;

        JsonNode root = mapper.readTree(httpClient.get(url));
        JsonNode rates = root.path("rates");

        Map<String, Object> payload = new LinkedHashMap<>();
        if (!rates.isMissingNode() && rates.has(to)) {
            payload.put("date", root.path("date").asText());
            payload.put("from", from);
            payload.put("to", to);
            payload.put("rate", rates.path(to).asDouble());
        } else {
            payload.put("error", "no currency data");
        }

        return new AggregatedRecord(getName(), params, Instant.now().toString(), payload);
    }
}
