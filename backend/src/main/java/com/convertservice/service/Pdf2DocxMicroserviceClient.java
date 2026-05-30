package com.convertservice.service;

import com.convertservice.config.Pdf2DocxServiceProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

@Service
@RequiredArgsConstructor
public class Pdf2DocxMicroserviceClient {
    private static final Logger LOGGER = Logger.getLogger(Pdf2DocxMicroserviceClient.class.getName());

    private final Pdf2DocxServiceProperties properties;

    public ConversionAttempt convert(Path inputPath, Path outputPath) {
        return convert(inputPath, outputPath, "/convert/pdf-to-docx");
    }

    public ConversionAttempt convertScannedPdf(Path inputPath, Path outputPath) {
        return convert(inputPath, outputPath, "/convert/scanned-pdf-to-docx");
    }

    private ConversionAttempt convert(Path inputPath, Path outputPath, String endpoint) {
        if (!properties.isEnabled()) {
            return ConversionAttempt.failed("pdf2docx service is disabled in application.yml");
        }

        try {
            HttpClient client = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                    .build();
            String boundary = "----ConvertServiceBoundary" + UUID.randomUUID();
            byte[] body = buildMultipartBody(inputPath, boundary);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(normalizeUrl(properties.getUrl()) + endpoint))
                    .version(HttpClient.Version.HTTP_1_1)
                    .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();

            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String message = "pdf2docx service returned HTTP " + response.statusCode() + ": "
                        + new String(response.body(), StandardCharsets.UTF_8);
                LOGGER.warning(message);
                return ConversionAttempt.failed(message);
            }
            if (response.body().length < properties.getMinOutputBytes()) {
                String message = "pdf2docx service returned too small DOCX: " + response.body().length + " bytes";
                LOGGER.warning(message);
                return ConversionAttempt.failed(message);
            }

            Files.createDirectories(outputPath.getParent());
            Files.write(outputPath, response.body());
            return ConversionAttempt.completed();
        } catch (IOException e) {
            String message = "pdf2docx service request failed: " + e.getMessage();
            LOGGER.log(Level.WARNING, message, e);
            return ConversionAttempt.failed(message);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            String message = "pdf2docx service request was interrupted";
            LOGGER.log(Level.WARNING, message, e);
            return ConversionAttempt.failed(message);
        } catch (RuntimeException e) {
            String message = "pdf2docx service request failed: " + e.getMessage();
            LOGGER.log(Level.WARNING, message, e);
            return ConversionAttempt.failed(message);
        }
    }

    private byte[] buildMultipartBody(Path inputPath, String boundary) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeAscii(output, "--" + boundary + "\r\n");
        writeAscii(output, "Content-Disposition: form-data; name=\"file\"; filename=\"input.pdf\"\r\n");
        writeAscii(output, "Content-Type: application/pdf\r\n\r\n");
        output.write(Files.readAllBytes(inputPath));
        writeAscii(output, "\r\n--" + boundary + "--\r\n");
        return output.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream output, String value) throws IOException {
        output.write(value.getBytes(StandardCharsets.US_ASCII));
    }

    private String normalizeUrl(String url) {
        if (url == null || url.isBlank()) {
            return "http://127.0.0.1:8090";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public record ConversionAttempt(boolean success, String message) {
        public static ConversionAttempt completed() {
            return new ConversionAttempt(true, "pdf2docx conversion completed");
        }

        public static ConversionAttempt failed(String message) {
            return new ConversionAttempt(false, message);
        }
    }
}
