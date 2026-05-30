package com.convertservice.repository;

import com.convertservice.model.Document;
import com.convertservice.model.enums.DocumentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {
    Page<Document> findByUserId(Long userId, Pageable pageable);
    List<Document> findByUserIdAndStatus(Long userId, DocumentStatus status);
    boolean existsByUserIdAndOriginalFilename(Long userId, String originalFilename);
    void deleteByUserIdAndStatus(Long userId, DocumentStatus status);
} 