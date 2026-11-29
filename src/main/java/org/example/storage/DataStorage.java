package org.example.storage;

import org.example.model.AggregatedRecord;

import java.io.IOException;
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
}
