package org.example.controller;

import org.example.model.AggregatedRecord;
import org.example.service.AggregatorService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

@RestController
public class DataController {
    private final AggregatorService service;

    public DataController(AggregatorService service) {
        this.service = service;
    }

    @GetMapping("/data")
    public List<AggregatedRecord> getData(@RequestParam(required = false) String source) throws IOException {
        return service.readData(source);
    }
}
