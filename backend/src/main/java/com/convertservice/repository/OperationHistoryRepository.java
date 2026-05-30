package com.convertservice.repository;

import com.convertservice.model.OperationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OperationHistoryRepository extends JpaRepository<OperationHistory, Long> {
    Page<OperationHistory> findByUserId(Long userId, Pageable pageable);
    List<OperationHistory> findByUserIdAndOperationType(Long userId, String operationType);
    List<OperationHistory> findByUserIdAndCreatedAtBetween(Long userId, LocalDateTime start, LocalDateTime end);
    List<OperationHistory> findByDocumentId(Long documentId);
    void deleteByUserIdAndCreatedAtBefore(Long userId, LocalDateTime date);
} 