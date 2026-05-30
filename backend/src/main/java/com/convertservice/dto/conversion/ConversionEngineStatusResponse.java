package com.convertservice.dto.conversion;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ConversionEngineStatusResponse {
    private boolean libreOfficeEnabled;
    private boolean libreOfficeAvailable;
    private String libreOfficePath;
    private String libreOfficeVersion;
    private int timeoutSeconds;
    private String tempDir;
    private boolean pdf2DocxServiceEnabled;
    private boolean pdf2DocxServiceAvailable;
    private String pdf2DocxServiceUrl;
    private int pdf2DocxServiceTimeoutSeconds;
    private String pdf2DocxServiceMessage;
    private String message;
}
