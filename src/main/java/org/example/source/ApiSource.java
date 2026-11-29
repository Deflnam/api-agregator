package org.example.source;

import org.example.model.AggregatedRecord;

import java.io.IOException;

public interface ApiSource {
    String getName();

    AggregatedRecord fetch(String params) throws IOException, InterruptedException;
}
