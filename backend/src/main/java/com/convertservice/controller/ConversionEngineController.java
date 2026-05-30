package com.convertservice.controller;

import com.convertservice.dto.conversion.ConversionEngineStatusResponse;
import com.convertservice.service.LibreOfficeHealthService;
import com.convertservice.service.Pdf2DocxHealthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/conversion-engine")
@RequiredArgsConstructor
public class ConversionEngineController {

    private final LibreOfficeHealthService libreOfficeHealthService;
    private final Pdf2DocxHealthService pdf2DocxHealthService;

    @GetMapping
    public ResponseEntity<ConversionEngineStatusResponse> getStatus() {
        ConversionEngineStatusResponse status = libreOfficeHealthService.getStatus();
        Pdf2DocxHealthService.Status pdf2DocxStatus = pdf2DocxHealthService.getStatus();
        status.setPdf2DocxServiceEnabled(pdf2DocxStatus.enabled());
        status.setPdf2DocxServiceAvailable(pdf2DocxStatus.available());
        status.setPdf2DocxServiceUrl(pdf2DocxStatus.url());
        status.setPdf2DocxServiceTimeoutSeconds(pdf2DocxStatus.timeoutSeconds());
        status.setPdf2DocxServiceMessage(pdf2DocxStatus.message());
        return ResponseEntity.ok(status);
    }
}
