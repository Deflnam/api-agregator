package org.example.storage;

import org.example.model.AggregatedRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public interface DataStorage {
    void save(List<AggregatedRecord> records, WriteMode mode) throws IOException;

    List<AggregatedRecord> readAll() throws IOException;

    default List<AggregatedRecord> readBySource(String source) throws IOException {
        if (source == null) {
            return readAll();
        }
        return readAll().stream()
                .filter(record -> source.equals(record.sourceName()))
                .toList();
    }

    default List<AggregatedRecord> prepareForSave(
            List<AggregatedRecord> records, WriteMode mode, Path path) throws IOException {
        List<AggregatedRecord> data = new ArrayList<>();
        if (mode == WriteMode.APPEND) {
            data.addAll(readAll());
        }
        data.addAll(records);

        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        return data;
    }
}
