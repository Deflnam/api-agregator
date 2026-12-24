package org.example.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.http.ApiHttpClient;
import org.example.model.AggregatedRecord;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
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
        if (parts.length != 2
                || !parts[0].trim().matches("[A-Za-z]{3}")
                || !parts[1].trim().matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException("Ожидаются коды валют в формате 'USD;EUR', получено: " + params);
        }

        String from = parts[0].trim().toUpperCase();
        String to = parts[1].trim().toUpperCase();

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
