package org.example.controller;

import org.example.dto.PollingStatusResponse;
import org.example.exception.GlobalExceptionHandler;
import org.example.exception.PollingAlreadyRunningException;
import org.example.model.AggregatedRecord;
import org.example.service.AggregatorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({PollingController.class, DataController.class})
@Import(GlobalExceptionHandler.class)
class ControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AggregatorService service;

    @Test
    void pollingEndpointsWork() throws Exception {
        mockMvc.perform(post("/polling/start").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("started"));

        mockMvc.perform(post("/polling/stop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("stopped"));

        when(service.getStatus()).thenReturn(new PollingStatusResponse(true, Map.of(), 2, 10));
        mockMvc.perform(get("/polling/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(true));
    }

    @Test
    void errorHandlersReturn400And409And500() throws Exception {
        doThrow(new IllegalArgumentException("bad")).when(service).startPolling(any());
        mockMvc.perform(post("/polling/start"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad"));

        doThrow(new PollingAlreadyRunningException("running")).when(service).startPolling(any());
        mockMvc.perform(post("/polling/start"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("running"));

        when(service.readData(null)).thenThrow(new IOException("disk error"));
        mockMvc.perform(get("/data"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("disk error"));
    }

    @Test
    void dataEndpointReturnsRecords() throws Exception {
        AggregatedRecord rec = new AggregatedRecord("openmeteo", "59;30", "now", Map.of("temp", 5));
        when(service.readData("openmeteo")).thenReturn(List.of(rec));

        mockMvc.perform(get("/data").param("source", "openmeteo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sourceName").value("openmeteo"));
    }
}
