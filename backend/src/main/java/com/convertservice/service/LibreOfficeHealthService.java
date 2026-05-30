package com.convertservice.service;

import com.convertservice.config.LibreOfficeProperties;
import com.convertservice.dto.conversion.ConversionEngineStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class LibreOfficeHealthService {

    private final LibreOfficeProperties properties;

    public ConversionEngineStatusResponse getStatus() {
        if (!properties.isEnabled()) {
            return baseBuilder(false)
                    .message("LibreOffice engine is disabled in application.yml")
                    .build();
        }

        Path executable = Path.of(properties.getPath());
        if (!Files.isRegularFile(executable)) {
            return baseBuilder(false)
                    .message("LibreOffice executable was not found")
                    .build();
        }

        try {
            Process process = new ProcessBuilder(properties.getPath(), "--version")
                    .redirectErrorStream(true)
                    .start();

            boolean finished = process.waitFor(Math.min(properties.getTimeoutSeconds(), 10), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return baseBuilder(true)
                        .message("LibreOffice executable exists, but version check timed out")
                        .build();
            }

            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            return baseBuilder(true)
                    .libreOfficeVersion(output.isBlank() ? null : output)
                    .message(process.exitValue() == 0
                            ? "LibreOffice engine is available"
                            : "LibreOffice executable exists, but version check failed")
                    .build();
        } catch (IOException e) {
            return baseBuilder(false)
                    .message("LibreOffice version check failed: " + e.getMessage())
                    .build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return baseBuilder(false)
                    .message("LibreOffice version check was interrupted")
                    .build();
        }
    }

    private ConversionEngineStatusResponse.ConversionEngineStatusResponseBuilder baseBuilder(boolean available) {
        return ConversionEngineStatusResponse.builder()
                .libreOfficeEnabled(properties.isEnabled())
                .libreOfficeAvailable(available)
                .libreOfficePath(properties.getPath())
                .tempDir(properties.getTempDir())
                .timeoutSeconds((int) Duration.ofSeconds(properties.getTimeoutSeconds()).toSeconds());
    }
}
