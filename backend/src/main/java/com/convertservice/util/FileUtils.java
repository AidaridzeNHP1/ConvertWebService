package com.convertservice.util;

import org.apache.commons.io.FilenameUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

public class FileUtils {
    
    public static String generateUniqueFileName(String originalFileName) {
        String extension = FilenameUtils.getExtension(originalFileName);
        return UUID.randomUUID().toString() + "." + extension;
    }
    
    public static void createDirectoryIfNotExists(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            Files.createDirectories(directory);
        }
    }
    
    public static String getFileExtension(String fileName) {
        return FilenameUtils.getExtension(fileName);
    }
    
    public static boolean isValidFileType(MultipartFile file, String[] allowedExtensions) {
        String extension = getFileExtension(file.getOriginalFilename());
        for (String allowedExtension : allowedExtensions) {
            if (allowedExtension.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }
    
    public static void saveFile(MultipartFile file, Path targetPath) throws IOException {
        createDirectoryIfNotExists(targetPath.getParent());
        Files.copy(file.getInputStream(), targetPath);
    }
} 