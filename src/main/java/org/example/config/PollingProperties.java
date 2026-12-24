package org.example.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "polling")
public class PollingProperties {
    private int maxConcurrentTasks = 2;
    private long intervalSeconds = 10;
    private String format = "json";
    private String mode = "append";
    private String filePath = "data/output.json";
    private Map<String, List<String>> sources = new LinkedHashMap<>();

    public int getMaxConcurrentTasks() {
        return maxConcurrentTasks;
    }

    public void setMaxConcurrentTasks(int maxConcurrentTasks) {
        this.maxConcurrentTasks = maxConcurrentTasks;
    }

    public long getIntervalSeconds() {
        return intervalSeconds;
    }

    public void setIntervalSeconds(long intervalSeconds) {
        this.intervalSeconds = intervalSeconds;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public Map<String, List<String>> getSources() {
        return sources;
    }

    public void setSources(Map<String, List<String>> sources) {
        this.sources = sources;
    }
}
