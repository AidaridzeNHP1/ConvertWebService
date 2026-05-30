package com.convertservice.config;

import com.convertservice.dto.conversion.ConversionEngineStatusResponse;
import com.convertservice.service.LibreOfficeHealthService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.logging.Level;
import java.util.logging.Logger;

@Component
@RequiredArgsConstructor
public class LibreOfficeStartupLogger implements ApplicationRunner {
    private static final Logger LOGGER = Logger.getLogger(LibreOfficeStartupLogger.class.getName());

    private final LibreOfficeHealthService healthService;

    @Override
    public void run(ApplicationArguments args) {
        ConversionEngineStatusResponse status = healthService.getStatus();
        if (status.isLibreOfficeAvailable()) {
            LOGGER.info("LibreOffice conversion engine is available: " + status.getLibreOfficeVersion());
        } else {
            LOGGER.log(Level.WARNING, "LibreOffice conversion engine is not available. Path: {0}. Reason: {1}",
                    new Object[]{status.getLibreOfficePath(), status.getMessage()});
        }
    }
}
