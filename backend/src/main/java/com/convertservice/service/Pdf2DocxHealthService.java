package com.convertservice.service;

import com.convertservice.config.Pdf2DocxServiceProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class Pdf2DocxHealthService {

    private final Pdf2DocxServiceProperties properties;

    public Status getStatus() {
        if (!properties.isEnabled()) {
            return new Status(false, false, properties.getUrl(), properties.getTimeoutSeconds(),
                    "pdf2docx service is disabled in application.yml");
        }

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(Math.min(properties.getTimeoutSeconds(), 5)))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(normalizeUrl(properties.getUrl()) + "/health"))
                    .timeout(Duration.ofSeconds(Math.min(properties.getTimeoutSeconds(), 5)))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            boolean available = response.statusCode() >= 200 && response.statusCode() < 300;
            return new Status(true, available, properties.getUrl(), properties.getTimeoutSeconds(),
                    available ? response.body() : "pdf2docx service returned HTTP " + response.statusCode());
        } catch (Exception e) {
            return new Status(true, false, properties.getUrl(), properties.getTimeoutSeconds(),
                    "pdf2docx service is not available: " + e.getMessage());
        }
    }

    private String normalizeUrl(String url) {
        if (url == null || url.isBlank()) {
            return "http://127.0.0.1:8090";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public record Status(
            boolean enabled,
            boolean available,
            String url,
            int timeoutSeconds,
            String message
    ) {
    }
}
