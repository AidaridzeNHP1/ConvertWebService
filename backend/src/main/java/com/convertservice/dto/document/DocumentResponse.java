package com.convertservice.dto.document;

import com.convertservice.model.enums.DocumentStatus;
import lombok.Data;
import lombok.Builder;
import java.time.LocalDateTime;

@Data
@Builder
public class DocumentResponse {
    private Long id;
    private String originalFilename;
    private String storedFilename;
    private String format;
    private Long size;
    private DocumentStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
} 