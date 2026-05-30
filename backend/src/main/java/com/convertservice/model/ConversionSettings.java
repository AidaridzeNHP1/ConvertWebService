package com.convertservice.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "conversion_settings")
public class ConversionSettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "format_from", nullable = false)
    private String formatFrom;

    @Column(name = "format_to", nullable = false)
    private String formatTo;

    @Column
    private String quality;

    @Column
    private boolean compression = false;

    @Column(name = "preserve_metadata")
    private boolean preserveMetadata = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
} 