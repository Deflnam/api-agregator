package org.example.http;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiHttpClientTest {

    @Test
    @SuppressWarnings("unchecked")
    void getReturnsBodyOn200() throws Exception {
        HttpClient mockClient = mock(HttpClient.class);
        HttpResponse<String> mockResponse = mock(HttpResponse.class);
        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn("{\"ok\":true}");
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        ApiHttpClient apiHttpClient = new ApiHttpClient(mockClient);
        String body = apiHttpClient.get("https://example.com/test");

        assertEquals("{\"ok\":true}", body);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getThrowsIOExceptionOnNon2xx() throws Exception {
        HttpClient mockClient = mock(HttpClient.class);
        HttpResponse<String> mockResponse = mock(HttpResponse.class);
        when(mockResponse.statusCode()).thenReturn(500);
        when(mockClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(mockResponse);

        ApiHttpClient apiHttpClient = new ApiHttpClient(mockClient);
        assertThrows(IOException.class, () -> apiHttpClient.get("https://example.com/fail"));
    }
}
