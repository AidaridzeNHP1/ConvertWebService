package com.convertservice.repository;

import com.convertservice.model.Conversion;
import com.convertservice.model.enums.ConversionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ConversionRepository extends JpaRepository<Conversion, Long> {
    List<Conversion> findByDocument_Id(Long documentId);

    Page<Conversion> findByDocument_Id(Long documentId, Pageable pageable);

    Page<Conversion> findByDocument_User_Id(Long userId, Pageable pageable);

    List<Conversion> findByStatus(ConversionStatus status);

    List<Conversion> findByDocument_IdAndStatus(Long documentId, ConversionStatus status);

    void deleteByDocument_Id(Long documentId);
} 