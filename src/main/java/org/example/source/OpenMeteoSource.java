package org.example.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.http.ApiHttpClient;
import org.example.model.AggregatedRecord;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class OpenMeteoSource implements ApiSource {
    private final ApiHttpClient httpClient;
    private final ObjectMapper mapper;

    public OpenMeteoSource(ApiHttpClient httpClient, ObjectMapper mapper) {
        this.httpClient = httpClient;
        this.mapper = mapper;
    }

    @Override
    public String getName() {
        return "openmeteo";
    }

    @Override
    public AggregatedRecord fetch(String params) throws IOException, InterruptedException {
        String[] parts = params.split(";");
        String lat = parts.length > 0 && !parts[0].isBlank() ? parts[0] : "59.93";
        String lon = parts.length > 1 && !parts[1].isBlank() ? parts[1] : "30.31";

        String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                + "&longitude=" + lon
                + "&current_weather=true";

        JsonNode root = mapper.readTree(httpClient.get(url));
        JsonNode cw = root.path("current_weather");

        Map<String, Object> payload = new LinkedHashMap<>();
        if (!cw.isMissingNode()) {
            payload.put("temperature", cw.path("temperature").asDouble());
            payload.put("windspeed", cw.path("windspeed").asDouble());
            payload.put("weathercode", cw.path("weathercode").asInt());
            payload.put("time", cw.path("time").asText());
        } else {
            payload.put("error", "no current_weather");
        }

        return new AggregatedRecord(getName(), params, Instant.now().toString(), payload);
    }
}
