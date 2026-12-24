package org.example.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.AggregatedRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void jsonStorageSaveAppendAndFilter(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("out.json");
        JsonStorage storage = new JsonStorage(file, mapper);
        assertTrue(storage.readAll().isEmpty());

        AggregatedRecord r1 = new AggregatedRecord("openmeteo", "59;30", "2026-11-29T10:00:00Z", Map.of("temp", 1));
        AggregatedRecord r2 = new AggregatedRecord("currency", "USD;EUR", "2026-11-29T10:01:00Z", Map.of("rate", 0.9));

        storage.save(List.of(r1), WriteMode.OVERWRITE);
        storage.save(List.of(r2), WriteMode.APPEND);

        assertEquals(2, storage.readAll().size());
        assertEquals(1, storage.readBySource("currency").size());
        assertEquals(2, storage.readBySource(null).size());
    }

    @Test
    void csvStorageSaveAppendFilterAndInvalidHeaders(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("out.csv");
        CsvStorage storage = new CsvStorage(file, mapper);
        assertTrue(storage.readAll().isEmpty());

        AggregatedRecord r1 = new AggregatedRecord("weather", "Moscow", "2026-11-29T10:00:00Z", Map.of("temp_C", "-5"));
        AggregatedRecord r2 = new AggregatedRecord("currency", "USD;EUR", "2026-11-29T10:01:00Z", Map.of("rate", 0.9));

        storage.save(List.of(r1), WriteMode.OVERWRITE);
        storage.save(List.of(r2), WriteMode.APPEND);

        assertEquals(2, storage.readAll().size());
        assertEquals(1, storage.readBySource("weather").size());

        Path badFile = tempDir.resolve("bad.csv");
        Files.writeString(badFile, "wrong,header\n1,2\n");
        CsvStorage badStorage = new CsvStorage(badFile, mapper);
        assertThrows(IOException.class, badStorage::readAll);
    }
}
