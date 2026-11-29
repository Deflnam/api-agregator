package org.example.cli;

import org.example.model.AggregatedRecord;
import org.example.service.AggregatorService;
import org.example.storage.DataStorage;
import org.example.storage.WriteMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class CommandLineHandler {
    private static final Logger log = LoggerFactory.getLogger(CommandLineHandler.class);

    private final AggregatorService service;
    private final DataStorage storage;

    public CommandLineHandler(AggregatorService service, DataStorage storage) {
        this.service = service;
        this.storage = storage;
    }

    public void run(String[] args) {
        boolean readMode = false;
        String sourceFilter = null;
        String apis = null;
        String params = null;
        WriteMode mode = WriteMode.OVERWRITE;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--read" -> readMode = true;
                case "--source" -> sourceFilter = nextArg(args, ++i);
                case "--apis" -> apis = nextArg(args, ++i);
                case "--params" -> params = nextArg(args, ++i);
                case "--mode" -> {
                    String value = nextArg(args, ++i);
                    mode = switch (value.toLowerCase()) {
                        case "overwrite" -> WriteMode.OVERWRITE;
                        case "append" -> WriteMode.APPEND;
                        default -> throw new IllegalArgumentException("Неизвестный режим записи: " + value);
                    };
                }
                case "--format", "--file" -> nextArg(args, ++i);
                default -> throw new IllegalArgumentException("Неизвестный аргумент: " + args[i]);
            }
        }

        if (readMode) {
            readAndPrint(sourceFilter);
        } else {
            if (apis == null || params == null) {
                throw new IllegalArgumentException("Для опроса укажите --apis и --params");
            }
            service.poll(apis.split(","), params.split("\\|"), mode);
        }
    }

    private void readAndPrint(String sourceFilter) {
        try {
            List<AggregatedRecord> list = storage.readBySource(sourceFilter);
            if (list.isEmpty()) {
                log.info("Записей не найдено");
                return;
            }
            for (AggregatedRecord record : list) {
                log.info("{}", record);
            }
        } catch (IOException e) {
            log.error("Ошибка чтения файла: {}", e.getMessage());
        }
    }

    private String nextArg(String[] args, int index) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Аргумент " + args[index - 1] + " требует значения");
        }
        return args[index];
    }
}
