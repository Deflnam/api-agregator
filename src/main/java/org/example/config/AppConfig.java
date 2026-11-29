package org.example.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
@EnableConfigurationProperties(PollingProperties.class)
public class AppConfig {

    @Bean(destroyMethod = "close")
    public HttpClient httpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService pollingExecutor(PollingProperties properties) {
        int poolSize = Math.max(1, properties.getMaxConcurrentTasks());
        return Executors.newScheduledThreadPool(poolSize);
    }
}
