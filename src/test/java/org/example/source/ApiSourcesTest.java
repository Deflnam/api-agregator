package org.example.source;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.http.ApiHttpClient;
import org.example.model.AggregatedRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiSourcesTest {
    private ApiHttpClient httpClient;
    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        httpClient = mock(ApiHttpClient.class);
        mapper = new ObjectMapper();
    }

    @Test
    void openMeteoParsesValidJsonAndValidatesParams() throws Exception {
        OpenMeteoSource source = new OpenMeteoSource(httpClient, mapper);
        when(httpClient.get(anyString())).thenReturn(
                "{\"current_weather\":{\"temperature\":12.5,\"windspeed\":4.2,\"weathercode\":1,\"time\":\"2026-11-29T12:00\"}}"
        );

        AggregatedRecord record = source.fetch("59.93;30.31");
        assertEquals("openmeteo", record.sourceName());
        assertEquals(12.5, record.payload().get("temperature"));

        when(httpClient.get(anyString())).thenReturn("{}");
        assertEquals("no current_weather", source.fetch("59.93;30.31").payload().get("error"));

        assertThrows(IllegalArgumentException.class, () -> source.fetch("123"));
        assertThrows(IllegalArgumentException.class, () -> source.fetch("abc;def"));
        assertThrows(IllegalArgumentException.class, () -> source.fetch("100;30"));
    }

    @Test
    void weatherParsesValidJsonAndValidatesParams() throws Exception {
        WeatherSource source = new WeatherSource(httpClient, mapper);
        when(httpClient.get(anyString())).thenReturn(
                "{\"current_condition\":[{\"temp_C\":\"-5\",\"humidity\":\"80\",\"weatherDesc\":[{\"value\":\"Sunny\"}]}]}"
        );

        AggregatedRecord record = source.fetch("Moscow");
        assertEquals("weather", record.sourceName());
        assertEquals("-5", record.payload().get("temp_C"));
        assertEquals("Sunny", record.payload().get("weatherDesc"));

        when(httpClient.get(anyString())).thenReturn("{}");
        assertEquals("no weather data", source.fetch("Moscow").payload().get("error"));

        assertThrows(IllegalArgumentException.class, () -> source.fetch("12345"));
    }

    @Test
    void currencyParsesValidJsonAndValidatesParams() throws Exception {
        CurrencySource source = new CurrencySource(httpClient, mapper);
        when(httpClient.get(anyString())).thenReturn(
                "{\"date\":\"2026-11-29\",\"rates\":{\"EUR\":0.92}}"
        );

        AggregatedRecord record = source.fetch("USD;EUR");
        assertEquals("currency", record.sourceName());
        assertEquals(0.92, record.payload().get("rate"));

        when(httpClient.get(anyString())).thenReturn("{\"rates\":{}}");
        assertEquals("no currency data", source.fetch("USD;EUR").payload().get("error"));

        assertThrows(IllegalArgumentException.class, () -> source.fetch("USD"));
        assertThrows(IllegalArgumentException.class, () -> source.fetch("123;456"));
    }

    @Test
    void universityParsesValidJsonAndValidatesParams() throws Exception {
        UniversitySource source = new UniversitySource(httpClient, mapper);
        when(httpClient.get(anyString())).thenReturn(
                "[{\"name\":\"SPbPU\",\"country\":\"Germany\",\"web_pages\":[\"https://spbstu.ru\"]}]"
        );

        AggregatedRecord record = source.fetch("Germany");
        assertEquals("universities", record.sourceName());
        assertEquals("SPbPU", record.payload().get("name"));

        when(httpClient.get(anyString())).thenReturn("[]");
        assertEquals("no universities found", source.fetch("Germany").payload().get("error"));

        assertThrows(IllegalArgumentException.class, () -> source.fetch("999"));
    }
}
