package com.convertservice.repository;

import com.convertservice.model.ConversionSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ConversionSettingsRepository extends JpaRepository<ConversionSettings, Long> {
    List<ConversionSettings> findByUserId(Long userId);
    Optional<ConversionSettings> findByUserIdAndFormatFromAndFormatTo(Long userId, String formatFrom, String formatTo);
    boolean existsByUserIdAndFormatFromAndFormatTo(Long userId, String formatFrom, String formatTo);
    void deleteByUserId(Long userId);
} 