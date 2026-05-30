package com.convertservice.controller;

import com.convertservice.dto.conversion.ConversionRequest;
import com.convertservice.dto.conversion.ConversionResponse;
import com.convertservice.service.DocumentConversionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversions")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ConversionController {

    private final DocumentConversionService documentConversionService;

    @PostMapping
    public ResponseEntity<ConversionResponse> convertDocument(
            @RequestBody ConversionRequest request) {
        // TODO: Implement conversion logic
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<Page<ConversionResponse>> getConversions(Pageable pageable) {
        // TODO: Implement get conversions logic
        return ResponseEntity.ok().build();
    }

    @GetMapping("/history")
    public ResponseEntity<List<ConversionResponse>> getConversionHistory() {
        return ResponseEntity.ok(documentConversionService.getConversionHistory());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConversionResponse> getConversion(@PathVariable Long id) {
        // TODO: Implement get conversion logic
        return ResponseEntity.ok().build();
    }

    @GetMapping("/document/{documentId}")
    public ResponseEntity<Page<ConversionResponse>> getDocumentConversions(
            @PathVariable Long documentId,
            Pageable pageable) {
        // TODO: Implement get document conversions logic
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConversion(@PathVariable Long id) {
        documentConversionService.deleteHistoryEntry(id);
        return ResponseEntity.ok().build();
    }
} 
