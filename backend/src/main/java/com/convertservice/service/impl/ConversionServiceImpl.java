package com.convertservice.service.impl;

import com.convertservice.dto.conversion.ConversionRequest;
import com.convertservice.dto.conversion.ConversionResponse;
import com.convertservice.model.Conversion;
import com.convertservice.model.Document;
import com.convertservice.model.enums.ConversionStatus;
import com.convertservice.repository.ConversionRepository;
import com.convertservice.service.ConversionService;
import com.convertservice.service.DocumentService;
import com.convertservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConversionServiceImpl implements ConversionService {

    private final ConversionRepository conversionRepository;
    private final DocumentService documentService;
    private final UserService userService;

    @Override
    @Transactional
    public ConversionResponse convertDocument(ConversionRequest request, Long userId) {
        if (request.getDocumentId() == null) {
            throw new RuntimeException("documentId is required");
        }
        userService.getUserById(userId);
        Document document = documentService.getDocumentEntity(request.getDocumentId());
        if (!document.getUser().getId().equals(userId)) {
            throw new RuntimeException("Document does not belong to user");
        }

        Conversion conversion = new Conversion();
        conversion.setDocument(document);
        conversion.setSourceFormat(extractFormat(document));
        conversion.setTargetFormat(request.getTargetFormat());
        conversion.setStatus(ConversionStatus.PENDING);

        conversion = conversionRepository.save(conversion);

        processConversion(conversion);

        Conversion updated = conversionRepository.findById(conversion.getId())
                .orElseThrow(() -> new RuntimeException("Conversion not found"));
        return mapToResponse(updated);
    }

    private static String extractFormat(Document document) {
        String name = document.getOriginalFilename();
        if (name != null && name.contains(".")) {
            return name.substring(name.lastIndexOf('.') + 1).toLowerCase();
        }
        if (document.getMimeType() != null && document.getMimeType().contains("/")) {
            return document.getMimeType().substring(document.getMimeType().indexOf('/') + 1);
        }
        return "bin";
    }

    @Override
    public ConversionResponse getConversion(Long id) {
        Conversion conversion = getConversionEntity(id);
        return mapToResponse(conversion);
    }

    @Override
    public Page<ConversionResponse> getUserConversions(Long userId, Pageable pageable) {
        return conversionRepository.findByDocument_User_Id(userId, pageable)
                .map(this::mapToResponse);
    }

    @Override
    public List<ConversionResponse> getDocumentConversions(Long documentId) {
        return conversionRepository.findByDocument_Id(documentId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<ConversionResponse> getConversionsByStatus(String status) {
        return conversionRepository.findByStatus(ConversionStatus.valueOf(status)).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteConversion(Long id) {
        conversionRepository.deleteById(id);
    }

    @Override
    public Conversion getConversionEntity(Long id) {
        return conversionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Conversion not found"));
    }

    @Override
    @Transactional
    public void updateConversion(Conversion conversion) {
        conversionRepository.save(conversion);
    }

    @Override
    @Async
    public void processConversion(Conversion conversion) {
        try {
            conversion.setStatus(ConversionStatus.IN_PROGRESS);
            conversion = conversionRepository.save(conversion);

            conversion.setStatus(ConversionStatus.COMPLETED);
            conversion.setResultPath("/converted/" + conversion.getId() + "." + conversion.getTargetFormat());
            conversion.setCompletedAt(LocalDateTime.now());
            conversionRepository.save(conversion);
        } catch (Exception e) {
            conversion.setStatus(ConversionStatus.FAILED);
            conversion.setErrorMessage(e.getMessage());
            conversionRepository.save(conversion);
            throw new RuntimeException("Conversion failed", e);
        }
    }

    private ConversionResponse mapToResponse(Conversion conversion) {
        Document d = conversion.getDocument();
        return ConversionResponse.builder()
                .fileName(d.getOriginalFilename())
                .fileUrl(conversion.getResultPath())
                .originalFormat(conversion.getSourceFormat())
                .targetFormat(conversion.getTargetFormat())
                .fileSize(d.getFileSize())
                .status(conversion.getStatus().name())
                .build();
    }
}
