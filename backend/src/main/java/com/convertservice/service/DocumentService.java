package com.convertservice.service;

import com.convertservice.dto.document.DocumentResponse;
import com.convertservice.model.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentService {
    DocumentResponse uploadDocument(MultipartFile file, Long userId);
    DocumentResponse getDocument(Long id);
    Page<DocumentResponse> getUserDocuments(Long userId, Pageable pageable);
    List<DocumentResponse> getUserDocumentsByStatus(Long userId, String status);
    byte[] downloadDocument(Long id);
    void deleteDocument(Long id);
    Document getDocumentEntity(Long id);
    void updateDocument(Document document);
} 