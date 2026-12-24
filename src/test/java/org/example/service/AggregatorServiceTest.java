package org.example.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.config.PollingProperties;
import org.example.dto.StartPollingRequest;
import org.example.exception.PollingAlreadyRunningException;
import org.example.model.AggregatedRecord;
import org.example.scheduler.PollingScheduler;
import org.example.source.ApiSource;
import org.example.storage.DataStorage;
import org.example.storage.WriteMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AggregatorServiceTest {
    private ApiSource mockSource;
    private PollingScheduler mockScheduler;
    private AggregatorService service;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        mockSource = mock(ApiSource.class);
        when(mockSource.getName()).thenReturn("openmeteo");

        PollingProperties props = new PollingProperties();
        props.setFilePath(tempDir.resolve("test.json").toString());
        props.setFormat("json");
        props.setMode("overwrite");
        props.setSources(Map.of("openmeteo", List.of("59.93;30.31")));

        mockScheduler = mock(PollingScheduler.class);
        service = new AggregatorService(List.of(mockSource), props, mockScheduler, new ObjectMapper());
    }

    @Test
    void startAndStopPolling() {
        when(mockScheduler.isRunning()).thenReturn(false);
        service.startPolling(null);
        verify(mockScheduler).start(anyList(), eq(10L));

        when(mockScheduler.isRunning()).thenReturn(true);
        assertThrows(PollingAlreadyRunningException.class, () -> service.startPolling(null));

        service.stopPolling();
        verify(mockScheduler).stop();
    }

    @Test
    void validatesBadStartRequests() {
        StartPollingRequest badSource = new StartPollingRequest(Map.of("unknown", List.of("a")), "json", "append");
        assertThrows(IllegalArgumentException.class, () -> service.startPolling(badSource));

        StartPollingRequest badFormat = new StartPollingRequest(null, "xml", "append");
        assertThrows(IllegalArgumentException.class, () -> service.startPolling(badFormat));

        StartPollingRequest badMode = new StartPollingRequest(null, "json", "invalid");
        assertThrows(IllegalArgumentException.class, () -> service.startPolling(badMode));
    }

    @Test
    void pollSingleHandlesSuccessAndErrors() throws Exception {
        DataStorage storage = mock(DataStorage.class);
        AggregatedRecord rec = new AggregatedRecord("openmeteo", "59;30", "now", Map.of());

        when(mockSource.fetch("ok")).thenReturn(rec);
        service.pollSingle(mockSource, "ok", storage);
        verify(storage).save(List.of(rec), WriteMode.APPEND);

        when(mockSource.fetch("bad")).thenThrow(new IllegalArgumentException("bad params"));
        service.pollSingle(mockSource, "bad", storage);

        when(mockSource.fetch("io")).thenThrow(new IOException("network"));
        service.pollSingle(mockSource, "io", storage);

        when(mockSource.fetch("int")).thenThrow(new InterruptedException("stop"));
        service.pollSingle(mockSource, "int", storage);
        assertTrue(Thread.interrupted());
    }

    @Test
    void statusAndReadData() throws IOException {
        when(mockScheduler.isRunning()).thenReturn(false);
        assertFalse(service.getStatus().running());
        assertEquals(0, service.readData(null).size());
    }
}
