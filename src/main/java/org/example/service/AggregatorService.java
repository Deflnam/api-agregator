package org.example.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.config.PollingProperties;
import org.example.dto.PollingStatusResponse;
import org.example.dto.StartPollingRequest;
import org.example.exception.PollingAlreadyRunningException;
import org.example.model.AggregatedRecord;
import org.example.scheduler.PollingScheduler;
import org.example.source.ApiSource;
import org.example.storage.CsvStorage;
import org.example.storage.DataStorage;
import org.example.storage.JsonStorage;
import org.example.storage.WriteMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AggregatorService {
    private static final Logger log = LoggerFactory.getLogger(AggregatorService.class);

    private final Map<String, ApiSource> sources;
    private final PollingProperties properties;
    private final PollingScheduler scheduler;
    private final ObjectMapper objectMapper;

    private volatile DataStorage currentStorage;
    private volatile Map<String, List<String>> activeSources = Map.of();

    public AggregatorService(
            List<ApiSource> sourceList,
            PollingProperties properties,
            PollingScheduler scheduler,
            ObjectMapper objectMapper
    ) {
        this.sources = new HashMap<>();
        for (ApiSource source : sourceList) {
            this.sources.put(source.getName(), source);
        }
        this.properties = properties;
        this.scheduler = scheduler;
        this.objectMapper = objectMapper;
        this.currentStorage = createStorage(properties.getFormat(), Path.of(properties.getFilePath()));
    }

    public synchronized void startPolling(StartPollingRequest request) {
        if (scheduler.isRunning()) {
            throw new PollingAlreadyRunningException("Опрос уже запущен");
        }

        String format = (request != null && request.format() != null && !request.format().isBlank())
                ? request.format() : properties.getFormat();
        String modeStr = (request != null && request.mode() != null && !request.mode().isBlank())
                ? request.mode() : properties.getMode();

        WriteMode initialMode = parseWriteMode(modeStr);
        Map<String, List<String>> resolvedSources = resolveSources(request);
        DataStorage storage = createStorage(format, resolveFilePath(format));

        if (initialMode == WriteMode.OVERWRITE) {
            try {
                storage.save(List.of(), WriteMode.OVERWRITE);
            } catch (IOException ex) {
                log.error("Ошибка инициализации файла: {}", ex.getMessage());
            }
        }

        List<Runnable> tasks = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : resolvedSources.entrySet()) {
            String sourceName = entry.getKey();
            ApiSource source = sources.get(sourceName);
            for (String params : entry.getValue()) {
                tasks.add(() -> pollSingle(source, params, storage));
            }
        }

        this.currentStorage = storage;
        this.activeSources = resolvedSources;
        scheduler.start(tasks, properties.getIntervalSeconds());
    }

    public synchronized void stopPolling() {
        scheduler.stop();
        activeSources = Map.of();
    }

    public PollingStatusResponse getStatus() {
        return new PollingStatusResponse(
                scheduler.isRunning(),
                activeSources,
                properties.getMaxConcurrentTasks(),
                properties.getIntervalSeconds()
        );
    }

    public List<AggregatedRecord> readData(String sourceFilter) throws IOException {
        return currentStorage.readBySource(sourceFilter);
    }

    public void pollSingle(ApiSource source, String params, DataStorage storage) {
        String apiName = source.getName();
        try {
            log.info("[START] {} params={}", apiName, params);
            AggregatedRecord record = source.fetch(params);
            storage.save(List.of(record), WriteMode.APPEND);
            log.info("[END] {} params={} OK", apiName, params);
        } catch (IllegalArgumentException ex) {
            log.error("[END] {} params={} INVALID_PARAMS: {}", apiName, params, ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.error("[END] {} params={} INTERRUPTED", apiName, params);
        } catch (IOException ex) {
            log.error("[END] {} params={} ERROR: {}", apiName, params, ex.getMessage());
        }
    }

    private Map<String, List<String>> resolveSources(StartPollingRequest request) {
        Map<String, List<String>> result = new LinkedHashMap<>(properties.getSources());
        if (request != null && request.sources() != null && !request.sources().isEmpty()) {
            result = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> entry : request.sources().entrySet()) {
                String name = entry.getKey();
                if (!sources.containsKey(name)) {
                    throw new IllegalArgumentException("Неизвестный источник: " + name);
                }
                List<String> paramsList = entry.getValue();
                if (paramsList == null || paramsList.isEmpty()) {
                    throw new IllegalArgumentException("Пустой список параметров для источника: " + name);
                }
                result.put(name, List.copyOf(paramsList));
            }
        }
        return result;
    }

    private WriteMode parseWriteMode(String mode) {
        return switch (mode.toLowerCase()) {
            case "overwrite" -> WriteMode.OVERWRITE;
            case "append" -> WriteMode.APPEND;
            default -> throw new IllegalArgumentException("Неизвестный режим записи: " + mode);
        };
    }

    private Path resolveFilePath(String format) {
        if (format.equalsIgnoreCase(properties.getFormat())) {
            return Path.of(properties.getFilePath());
        }
        return "csv".equalsIgnoreCase(format) ? Path.of("data/output.csv") : Path.of("data/output.json");
    }

    private DataStorage createStorage(String format, Path path) {
        return switch (format.toLowerCase()) {
            case "csv" -> new CsvStorage(path, objectMapper);
            case "json" -> new JsonStorage(path, objectMapper);
            default -> throw new IllegalArgumentException("Неподдерживаемый формат: " + format);
        };
    }
}
