package org.example.storage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.example.model.AggregatedRecord;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CsvStorage implements DataStorage {
    private static final List<String> HEADERS = List.of(
            "source", "params", "fetchedAt", "payload"
    );

    private final Path path;
    private final ObjectMapper objectMapper;

    public CsvStorage(Path path, ObjectMapper objectMapper) {
        this.path = path;
        this.objectMapper = objectMapper;
    }

    @Override
    public void save(List<AggregatedRecord> records, WriteMode mode) throws IOException {
        List<AggregatedRecord> data = new ArrayList<>();

        if (mode == WriteMode.APPEND) {
            data.addAll(readAll());
        }
        data.addAll(records);

        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(HEADERS.toArray(new String[0]))
                .get();

        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, format)) {
            for (AggregatedRecord record : data) {
                printer.printRecord(
                        record.sourceName(),
                        record.requestParams(),
                        record.fetchedAt(),
                        objectMapper.writeValueAsString(record.payload())
                );
            }
        }
    }

    @Override
    public List<AggregatedRecord> readAll() throws IOException {
        if (Files.notExists(path) || Files.size(path) == 0) {
            return List.of();
        }

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        List<AggregatedRecord> records = new ArrayList<>();

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
             CSVParser parser = CSVParser.builder()
                     .setReader(reader)
                     .setFormat(format)
                     .get()) {

            if (!parser.getHeaderNames().equals(HEADERS)) {
                throw new IOException("Invalid CSV headers");
            }

            for (CSVRecord row : parser) {
                if (row.size() != HEADERS.size()) {
                    throw new IOException("Invalid CSV record");
                }
                Map<String, Object> payload = objectMapper.readValue(
                        row.get("payload"), new TypeReference<>() {}
                );
                records.add(new AggregatedRecord(
                        row.get("source"),
                        row.get("params"),
                        row.get("fetchedAt"),
                        payload
                ));
            }
        }
        return records;
    }
}
