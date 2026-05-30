package com.convertservice.service;

import com.convertservice.dto.conversion.ConversionRequest;
import com.convertservice.dto.conversion.ConversionResponse;
import com.convertservice.model.Conversion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ConversionService {
    ConversionResponse convertDocument(ConversionRequest request, Long userId);
    ConversionResponse getConversion(Long id);
    Page<ConversionResponse> getUserConversions(Long userId, Pageable pageable);
    List<ConversionResponse> getDocumentConversions(Long documentId);
    List<ConversionResponse> getConversionsByStatus(String status);
    void deleteConversion(Long id);
    Conversion getConversionEntity(Long id);
    void updateConversion(Conversion conversion);
    void processConversion(Conversion conversion);
} 