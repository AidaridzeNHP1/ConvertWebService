package com.convertservice.dto.conversion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConversionResponse {
    private Long id;
    private String fileName;
    private String fileUrl;
    private String downloadUrl;
    private String originalFormat;
    private String targetFormat;
    private Long fileSize;
    private String status;
    private String createdAt;
} 
