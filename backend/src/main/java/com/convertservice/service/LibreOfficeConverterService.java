package com.convertservice.service;

import com.convertservice.config.LibreOfficeProperties;
import com.convertservice.exception.FileProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class LibreOfficeConverterService {

    private static final List<String> SUPPORTED_SOURCES = List.of("doc", "docx", "html", "htm");
    private static final List<String> SUPPORTED_TARGETS = List.of("pdf", "docx", "html", "txt");

    private final LibreOfficeProperties properties;

    public boolean supports(String sourceFormat, String targetFormat) {
        String source = normalize(sourceFormat);
        String target = normalize(targetFormat);
        return properties.isEnabled()
                && SUPPORTED_SOURCES.contains(source)
                && SUPPORTED_TARGETS.contains(target)
                && !source.equals(target);
    }

    public void convert(Path inputPath, Path outputPath, String targetFormat) {
        if (!properties.isEnabled()) {
            throw new FileProcessingException("LibreOffice engine is disabled in application.yml");
        }
        if (!Files.isRegularFile(Path.of(properties.getPath()))) {
            throw new FileProcessingException("LibreOffice executable was not found");
        }

        Path workDir = null;
        try {
            Path tempRoot = Path.of(properties.getTempDir());
            Files.createDirectories(tempRoot);
            workDir = Files.createTempDirectory(tempRoot, "conversion-");
            Path outDir = workDir.resolve("out");
            Path profileDir = workDir.resolve("profile");
            Files.createDirectories(outDir);
            Files.createDirectories(profileDir);
            Path safeInputPath = copyToSafeInputPath(inputPath, workDir);

            Process process = new ProcessBuilder(
                    properties.getPath(),
                    "--headless",
                    "--nologo",
                    "--nofirststartwizard",
                    "--nodefault",
                    "--nolockcheck",
                    "-env:UserInstallation=" + profileDir.toUri(),
                    "--convert-to",
                    getLibreOfficeTarget(targetFormat),
                    "--outdir",
                    outDir.toAbsolutePath().toString(),
                    safeInputPath.toAbsolutePath().toString()
            )
                    .redirectErrorStream(true)
                    .start();

            boolean finished = process.waitFor(properties.getTimeoutSeconds(), TimeUnit.SECONDS);
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (!finished) {
                process.destroyForcibly();
                throw new FileProcessingException("LibreOffice conversion timed out");
            }
            if (process.exitValue() != 0) {
                throw new FileProcessingException("LibreOffice conversion failed: " + output);
            }

            Path generatedFile = findGeneratedFile(outDir, targetFormat);
            Files.createDirectories(outputPath.getParent());
            Files.move(generatedFile, outputPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new FileProcessingException("LibreOffice conversion failed: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FileProcessingException("LibreOffice conversion was interrupted", e);
        } finally {
            if (workDir != null) {
                deleteDirectoryQuietly(workDir);
            }
        }
    }

    private Path findGeneratedFile(Path outDir, String targetFormat) throws IOException {
        String extension = "." + normalize(targetFormat);
        try (var stream = Files.list(outDir)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension))
                    .findFirst()
                    .orElseThrow(() -> new FileProcessingException("LibreOffice did not create the expected output file"));
        }
    }

    private Path copyToSafeInputPath(Path inputPath, Path workDir) throws IOException {
        String fileName = inputPath.getFileName().toString();
        int lastDotIndex = fileName.lastIndexOf('.');
        String extension = lastDotIndex == -1 ? "" : fileName.substring(lastDotIndex).toLowerCase(Locale.ROOT);
        Path safeInputPath = workDir.resolve("input" + extension);
        Files.copy(inputPath, safeInputPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        return safeInputPath;
    }

    private String getLibreOfficeTarget(String targetFormat) {
        return switch (normalize(targetFormat)) {
            case "html" -> "html";
            case "docx" -> "docx";
            case "txt" -> "txt:Text";
            case "pdf" -> getPdfExportTarget();
            default -> throw new FileProcessingException("Unsupported LibreOffice target format: " + targetFormat);
        };
    }

    private String getPdfExportTarget() {
        LibreOfficeProperties.Pdf pdf = properties.getPdf();
        String filter = (pdf.getFilter() == null || pdf.getFilter().isBlank())
                ? "writer_pdf_Export"
                : pdf.getFilter();
        return "pdf:" + filter + ":" + buildPdfExportOptions(pdf);
    }

    private String buildPdfExportOptions(LibreOfficeProperties.Pdf pdf) {
        StringBuilder options = new StringBuilder("{");
        appendLongOption(options, "Quality", clamp(pdf.getImageQuality(), 1, 100));
        appendBooleanOption(options, "ReduceImageResolution", pdf.isReduceImageResolution());
        appendLongOption(options, "MaxImageResolution", Math.max(1, pdf.getMaxImageResolution()));
        appendBooleanOption(options, "UseTaggedPDF", pdf.isUseTaggedPdf());
        appendBooleanOption(options, "ExportBookmarks", pdf.isExportBookmarks());
        appendBooleanOption(options, "EmbedStandardFonts", pdf.isEmbedStandardFonts());
        if (pdf.isUsePdfA()) {
            appendLongOption(options, "SelectPdfVersion", 1);
        }
        return options.append("}").toString();
    }

    private void appendLongOption(StringBuilder options, String name, int value) {
        appendCommaIfNeeded(options);
        options.append("\"")
                .append(name)
                .append("\":{\"type\":\"long\",\"value\":\"")
                .append(value)
                .append("\"}");
    }

    private void appendBooleanOption(StringBuilder options, String name, boolean value) {
        appendCommaIfNeeded(options);
        options.append("\"")
                .append(name)
                .append("\":{\"type\":\"boolean\",\"value\":\"")
                .append(value)
                .append("\"}");
    }

    private void appendCommaIfNeeded(StringBuilder options) {
        if (options.length() > 1) {
            options.append(",");
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private String normalize(String format) {
        return format == null ? "" : format.toLowerCase(Locale.ROOT);
    }

    private void deleteDirectoryQuietly(Path dir) {
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Temporary conversion files can be left for the OS if LibreOffice still holds a handle.
                }
            });
        } catch (IOException ignored) {
            // Best-effort cleanup only.
        }
    }
}
