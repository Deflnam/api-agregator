package org.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.cli.CommandLineHandler;
import org.example.http.ApiHttpClient;
import org.example.service.AggregatorService;
import org.example.source.ApiSource;
import org.example.source.CurrencySource;
import org.example.source.OpenMeteoSource;
import org.example.source.UniversitySource;
import org.example.source.WeatherSource;
import org.example.storage.CsvStorage;
import org.example.storage.DataStorage;
import org.example.storage.JsonStorage;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.util.List;

public class AppFactory {

    public CommandLineHandler createCli(HttpClient httpClient, String format, Path filePath) {
        ApiHttpClient apiHttpClient = new ApiHttpClient(httpClient);
        ObjectMapper mapper = new ObjectMapper();

        List<ApiSource> sources = List.of(
                new OpenMeteoSource(apiHttpClient, mapper),
                new WeatherSource(apiHttpClient, mapper),
                new CurrencySource(apiHttpClient, mapper),
                new UniversitySource(apiHttpClient, mapper)
        );

        DataStorage storage = createStorage(format, filePath, mapper);
        AggregatorService service = new AggregatorService(sources, storage);

        return new CommandLineHandler(service, storage);
    }

    private DataStorage createStorage(String format, Path filePath, ObjectMapper mapper) {
        return switch (format.toLowerCase()) {
            case "csv" -> new CsvStorage(filePath, mapper);
            case "json" -> new JsonStorage(filePath, mapper);
            default -> throw new IllegalArgumentException("Неподдерживаемый формат: " + format);
        };
    }
}
