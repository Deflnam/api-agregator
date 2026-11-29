package org.example.service;

import org.example.model.AggregatedRecord;
import org.example.source.ApiSource;
import org.example.storage.DataStorage;
import org.example.storage.WriteMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AggregatorService {
    private static final Logger log = LoggerFactory.getLogger(AggregatorService.class);

    private final Map<String, ApiSource> sources;
    private final DataStorage storage;

    public AggregatorService(List<ApiSource> sourceList, DataStorage storage) {
        this.sources = new HashMap<>();
        for (ApiSource source : sourceList) {
            this.sources.put(source.getName(), source);
        }
        this.storage = storage;
    }

    public void poll(String[] apiNames, String[] paramsArray, WriteMode mode) {
        if (apiNames.length != paramsArray.length) {
            throw new IllegalArgumentException(
                    "Количество API и параметров не совпадает: " + apiNames.length + " vs " + paramsArray.length);
        }

        List<AggregatedRecord> results = new ArrayList<>();

        for (int i = 0; i < apiNames.length; i++) {
            String apiName = apiNames[i].trim();
            String params = paramsArray[i].trim();
            ApiSource source = sources.get(apiName);

            if (source == null) {
                log.warn("Неизвестный источник: {}", apiName);
                continue;
            }

            try {
                log.info("[START] {} params={}", apiName, params);
                AggregatedRecord record = source.fetch(params);
                results.add(record);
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

        try {
            storage.save(results, mode);
            log.info("Сохранено записей: {}", results.size());
        } catch (IOException ex) {
            log.error("Ошибка сохранения данных: {}", ex.getMessage());
        }
    }
}
