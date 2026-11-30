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
        double[] coords = parseCoordinates(params);
        String url = buildUrl(coords[0], coords[1]);
        String body = httpClient.get(url);
        Map<String, Object> payload = parsePayload(body);

        return new AggregatedRecord(getName(), params, Instant.now().toString(), payload);
    }

    private double[] parseCoordinates(String params) {
        String[] parts = params.split(";");
        if (parts.length != 2) {
            throw new IllegalArgumentException(
                    "Ожидаются координаты в формате 'широта;долгота', например 59.93;30.31"
            );
        }

        double lat;
        double lon;
        try {
            lat = Double.parseDouble(parts[0].trim());
            lon = Double.parseDouble(parts[1].trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Координаты должны быть числами: " + params);
        }

        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Координаты вне допустимого диапазона: " + params);
        }

        return new double[]{lat, lon};
    }

    private String buildUrl(double lat, double lon) {
        return "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                + "&longitude=" + lon
                + "&current_weather=true";
    }

    private Map<String, Object> parsePayload(String body) throws IOException {
        JsonNode root = mapper.readTree(body);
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
        return payload;
    }
}