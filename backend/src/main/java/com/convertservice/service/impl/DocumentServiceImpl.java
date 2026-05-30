package com.convertservice.service.impl;

import com.convertservice.dto.document.DocumentResponse;
import com.convertservice.model.Document;
import com.convertservice.model.User;
import com.convertservice.model.enums.DocumentStatus;
import com.convertservice.repository.DocumentRepository;
import com.convertservice.service.DocumentService;
import com.convertservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final UserService userService;

    @Value("${app.file.upload-dir}")
    private String uploadDir;

    @Override
    @Transactional
    public DocumentResponse uploadDocument(MultipartFile file, Long userId) {
        try {
            User user = userService.getUserById(userId);
            String originalFilename = file.getOriginalFilename();
            String extension = getFileExtension(originalFilename);
            String storedFilename = UUID.randomUUID().toString() + "." + extension;

            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Save file
            Path filePath = uploadPath.resolve(storedFilename);
            Files.copy(file.getInputStream(), filePath);

            Document document = new Document();
            document.setUser(user);
            document.setOriginalFilename(originalFilename);
            document.setStoredFilename(storedFilename);
            document.setMimeType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
            document.setFileSize(file.getSize());
            document.setStatus(DocumentStatus.UPLOADED);

            document = documentRepository.save(document);
            return mapToResponse(document);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }
    }

    @Override
    public DocumentResponse getDocument(Long id) {
        Document document = getDocumentEntity(id);
        return mapToResponse(document);
    }

    @Override
    public Page<DocumentResponse> getUserDocuments(Long userId, Pageable pageable) {
        return documentRepository.findByUserId(userId, pageable)
                .map(this::mapToResponse);
    }

    @Override
    public List<DocumentResponse> getUserDocumentsByStatus(Long userId, String status) {
        return documentRepository.findByUserIdAndStatus(userId, DocumentStatus.valueOf(status))
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public byte[] downloadDocument(Long id) {
        try {
            Document document = getDocumentEntity(id);
            Path filePath = Paths.get(uploadDir).resolve(document.getStoredFilename());
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file", e);
        }
    }

    @Override
    @Transactional
    public void deleteDocument(Long id) {
        try {
            Document document = getDocumentEntity(id);
            Path filePath = Paths.get(uploadDir).resolve(document.getStoredFilename());
            Files.deleteIfExists(filePath);
            documentRepository.delete(document);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete file", e);
        }
    }

    @Override
    public Document getDocumentEntity(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }

    @Override
    @Transactional
    public void updateDocument(Document document) {
        documentRepository.save(document);
    }

    private DocumentResponse mapToResponse(Document document) {
        String fmt = document.getOriginalFilename();
        if (fmt != null && fmt.contains(".")) {
            fmt = fmt.substring(fmt.lastIndexOf('.') + 1).toLowerCase();
        } else {
            fmt = document.getMimeType();
        }
        return DocumentResponse.builder()
                .id(document.getId())
                .originalFilename(document.getOriginalFilename())
                .storedFilename(document.getStoredFilename())
                .format(fmt)
                .size(document.getFileSize())
                .status(document.getStatus())
                .createdAt(document.getCreatedAt())
                .updatedAt(document.getUpdatedAt())
                .build();
    }

    private String getFileExtension(String filename) {
        return filename.substring(filename.lastIndexOf(".") + 1);
    }
} 