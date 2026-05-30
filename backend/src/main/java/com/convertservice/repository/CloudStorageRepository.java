package com.convertservice.repository;

import com.convertservice.model.CloudStorage;
import com.convertservice.model.enums.CloudProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface CloudStorageRepository extends JpaRepository<CloudStorage, Long> {
    List<CloudStorage> findByUserId(Long userId);
    Optional<CloudStorage> findByUserIdAndProvider(Long userId, CloudProvider provider);
    boolean existsByUserIdAndProvider(Long userId, CloudProvider provider);
    void deleteByUserIdAndProvider(Long userId, CloudProvider provider);
} 