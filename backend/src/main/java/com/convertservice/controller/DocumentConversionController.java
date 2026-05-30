package com.convertservice.controller;

import com.convertservice.dto.conversion.ConversionRequest;
import com.convertservice.dto.conversion.ConversionResponse;
import com.convertservice.service.DocumentConversionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/conversion")
@RequiredArgsConstructor
public class DocumentConversionController {

    private final DocumentConversionService conversionService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ConversionResponse> convertDocument(
            @Valid @ModelAttribute ConversionRequest request
    ) {
        return ResponseEntity.ok(conversionService.convertDocument(request));
    }
} 
