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
public class UniversitySource implements ApiSource {
    private final ApiHttpClient httpClient;
    private final ObjectMapper mapper;

    public UniversitySource(ApiHttpClient httpClient, ObjectMapper mapper) {
        this.httpClient = httpClient;
        this.mapper = mapper;
    }

    @Override
    public String getName() {
        return "universities";
    }

    @Override
    public AggregatedRecord fetch(String params) throws IOException, InterruptedException {
        if (!params.matches("[\\p{L}\\s-]+")) {
            throw new IllegalArgumentException("Название страны должно содержать только буквы: " + params);
        }

        String country = URLEncoder.encode(params, StandardCharsets.UTF_8);
        //noinspection HttpUrlsUsage
        String url = "http://universities.hipolabs.com/search?country=" + country;

        JsonNode root = mapper.readTree(httpClient.get(url));

        Map<String, Object> payload = new LinkedHashMap<>();
        if (root.isArray() && !root.isEmpty()) {
            JsonNode uni = root.get(0);
            JsonNode pages = uni.path("web_pages");
            payload.put("name", uni.path("name").asText());
            payload.put("country", uni.path("country").asText());
            payload.put("web_page", (pages.isArray() && !pages.isEmpty()) ? pages.get(0).asText() : "");
        } else {
            payload.put("error", "no universities found");
        }

        return new AggregatedRecord(getName(), params, Instant.now().toString(), payload);
    }
}
