package org.example.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.http.ApiHttpClient;
import org.example.model.AggregatedRecord;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class WeatherSource implements ApiSource {
    private final ApiHttpClient httpClient;
    private final ObjectMapper mapper;

    public WeatherSource(ApiHttpClient httpClient, ObjectMapper mapper) {
        this.httpClient = httpClient;
        this.mapper = mapper;
    }

    @Override
    public String getName() {
        return "weather";
    }

    @Override
    public AggregatedRecord fetch(String params) throws IOException, InterruptedException {
        if (!params.matches("[\\p{L}\\s-]+")) {
            throw new IllegalArgumentException("Название города должно содержать только буквы: " + params);
        }

        String city = URLEncoder.encode(params, StandardCharsets.UTF_8);
        String url = "https://wttr.in/" + city + "?format=j1";

        JsonNode root = mapper.readTree(httpClient.get(url));
        JsonNode current = root.path("current_condition");

        Map<String, Object> payload = new LinkedHashMap<>();
        if (current.isArray() && !current.isEmpty()) {
            JsonNode cond = current.get(0);
            JsonNode desc = cond.path("weatherDesc");
            payload.put("temp_C", cond.path("temp_C").asText());
            payload.put("weatherDesc", (desc.isArray() && !desc.isEmpty()) ? desc.get(0).path("value").asText() : "");
            payload.put("humidity", cond.path("humidity").asText());
        } else {
            payload.put("error", "no weather data");
        }

        return new AggregatedRecord(getName(), params, Instant.now().toString(), payload);
    }
}
