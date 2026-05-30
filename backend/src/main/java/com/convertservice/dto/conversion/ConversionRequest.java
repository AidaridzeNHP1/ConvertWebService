package com.convertservice.dto.conversion;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConversionRequest {
    /** Used by multipart conversion flow ({@link com.convertservice.controller.DocumentConversionController}). */
    private MultipartFile file;

    /** Used by JSON conversion flow ({@link com.convertservice.controller.ConversionController}). */
    private Long documentId;

    @NotBlank(message = "Target format is required")
    private String targetFormat;

    private String outputFileName;

    private Integer quality;

    private Boolean compress;
} 