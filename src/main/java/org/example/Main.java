package org.example;

import org.example.cli.CommandLineHandler;
import org.example.config.AppFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        String format = findOption(args, "--format", "json");
        String defaultFile = "csv".equalsIgnoreCase(format) ? "data/output.csv" : "data/output.json";
        Path filePath = Path.of(findOption(args, "--file", defaultFile));

        try (HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build()) {
            AppFactory factory = new AppFactory();
            CommandLineHandler handler = factory.createCli(httpClient, format, filePath);
            handler.run(args);
        } catch (IllegalArgumentException e) {
            log.error("Ошибка аргументов: {}", e.getMessage());
        }
    }

    private static String findOption(String[] args, String flag, String defaultValue) {
        for (int i = 0; i < args.length - 1; i++) {
            if (flag.equals(args[i])) {
                return args[i + 1];
            }
        }
        return defaultValue;
    }
}
