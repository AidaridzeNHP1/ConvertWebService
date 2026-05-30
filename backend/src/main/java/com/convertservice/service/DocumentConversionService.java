package com.convertservice.service;

import com.convertservice.dto.conversion.ConversionRequest;
import com.convertservice.dto.conversion.ConversionResponse;
import com.convertservice.exception.FileProcessingException;
import com.convertservice.exception.ResourceNotFoundException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.opensagres.poi.xwpf.converter.pdf.PdfConverter;
import fr.opensagres.poi.xwpf.converter.pdf.PdfOptions;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.xwpf.usermodel.BreakType;
import org.apache.poi.xwpf.usermodel.Document;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.tika.exception.TikaException;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageSz;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STPageOrientation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;
import org.xml.sax.SAXException;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

@Service
@RequiredArgsConstructor
public class DocumentConversionService {
    private static final Logger LOGGER = Logger.getLogger(DocumentConversionService.class.getName());
    private static final int PDF_TO_DOCX_RENDER_DPI = 200;
    private static final float PDF_TO_DOCX_JPEG_QUALITY = 0.92f;
    private static final long PDF_DOCX_MARGIN_TWIPS = 360;
    private static final int EMU_PER_TWIP = 635;
    private static final int PDF_TEXT_LAYER_MIN_CHARS = 80;

    @Value("${app.file.upload-dir}")
    private String uploadDir;

    @Value("#{'${app.file.allowed-extensions:pdf,docx,doc,txt}'.split(',')}")
    private List<String> allowedExtensions;

    private final TikaService tikaService;
    private final ObjectMapper objectMapper;
    private final LibreOfficeConverterService libreOfficeConverterService;
    private final Pdf2DocxMicroserviceClient pdf2DocxMicroserviceClient;
    private static final List<String> TARGET_FORMATS = List.of("txt", "html", "pdf", "docx");

    public ConversionResponse convertDocument(ConversionRequest request) {
        String username = getCurrentUsername();
        if (request.getFile() == null || request.getFile().isEmpty()) {
            throw new FileProcessingException("File is required");
        }
        validateFile(request.getFile());
        validateTargetFormat(request.getTargetFormat());

        try {
            Path uploadPath = getUserUploadPath(username);

            String originalFileName = request.getFile().getOriginalFilename();
            String fileExtension = getFileExtension(originalFileName);
            String uniqueFileName = UUID.randomUUID() + "." + fileExtension;
            String outputFileName = buildOutputFileName(request.getOutputFileName(), request.getTargetFormat());

            Path filePath = uploadPath.resolve(uniqueFileName);
            Files.copy(request.getFile().getInputStream(), filePath);

            String mimeType = tikaService.detectMimeType(filePath);
            if (!tikaService.isTextBased(mimeType)) {
                throw new FileProcessingException("Unsupported file type: " + mimeType);
            }

            Path outputPath = uploadPath.resolve(outputFileName);
            convertFile(filePath, outputPath, fileExtension, request.getTargetFormat());
            Files.deleteIfExists(filePath);

            String fileUrl = buildDownloadUrl(username, outputFileName);
            ConversionResponse response = ConversionResponse.builder()
                    .id(System.currentTimeMillis())
                    .fileName(outputFileName)
                    .fileUrl(fileUrl)
                    .downloadUrl(fileUrl)
                    .originalFormat(fileExtension)
                    .targetFormat(request.getTargetFormat())
                    .fileSize(Files.size(outputPath))
                    .status("COMPLETED")
                    .createdAt(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                    .build();

            saveHistoryEntry(response);
            return response;
        } catch (IOException | TikaException | SAXException e) {
            throw new FileProcessingException("Error processing file: " + e.getMessage(), e);
        }
    }

    public List<ConversionResponse> getConversionHistory() {
        return getConversionHistory(getCurrentUsername());
    }

    public List<ConversionResponse> getConversionHistory(String username) {
        try {
            Path historyPath = getHistoryPath(username);
            if (!Files.exists(historyPath)) {
                return List.of();
            }
            List<ConversionResponse> history = objectMapper.readValue(
                    Files.readString(historyPath, StandardCharsets.UTF_8),
                    new TypeReference<List<ConversionResponse>>() {}
            );
            return history.stream()
                    .sorted(Comparator.comparing(ConversionResponse::getCreatedAt).reversed())
                    .toList();
        } catch (IOException e) {
            throw new FileProcessingException("Error loading conversion history: " + e.getMessage(), e);
        }
    }

    public void deleteHistoryEntry(Long id) {
        String username = getCurrentUsername();
        try {
            List<ConversionResponse> history = new ArrayList<>(getConversionHistory(username));
            ConversionResponse removed = history.stream()
                    .filter(item -> id.equals(item.getId()))
                    .findFirst()
                    .orElseThrow(() -> new FileProcessingException("Conversion not found"));

            history.removeIf(item -> id.equals(item.getId()));
            Files.deleteIfExists(getUserUploadPath(username).resolve(removed.getFileName()));
            writeHistory(username, history);
        } catch (IOException e) {
            throw new FileProcessingException("Error deleting conversion: " + e.getMessage(), e);
        }
    }

    public Path getCurrentUserConversionFile(String usernamePath, String fileName) {
        String username = getCurrentUsername();
        if (!safePathName(username).equals(usernamePath)) {
            throw new AccessDeniedException("You cannot access another user's file");
        }

        boolean belongsToHistory = getConversionHistory(username).stream()
                .anyMatch(item -> fileName.equals(item.getFileName()));
        if (!belongsToHistory) {
            throw new ResourceNotFoundException("Conversion file not found in user history");
        }

        try {
            Path userPath = getUserUploadPath(username).toAbsolutePath().normalize();
            Path filePath = userPath.resolve(fileName).normalize();
            if (!filePath.startsWith(userPath) || !Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                throw new ResourceNotFoundException("Conversion file not found");
            }
            return filePath;
        } catch (IOException e) {
            throw new FileProcessingException("Error loading conversion file: " + e.getMessage(), e);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileProcessingException("File is empty");
        }

        String fileExtension = getFileExtension(file.getOriginalFilename());
        if (!allowedExtensions.contains(fileExtension.toLowerCase())) {
            throw new FileProcessingException("File type not allowed. Allowed types: " +
                    String.join(", ", allowedExtensions));
        }
    }

    private void validateTargetFormat(String targetFormat) {
        if (targetFormat == null || !TARGET_FORMATS.contains(targetFormat.toLowerCase())) {
            throw new FileProcessingException("Target format not allowed. Allowed formats: " +
                    String.join(", ", TARGET_FORMATS));
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int lastDotIndex = fileName.lastIndexOf(".");
        return lastDotIndex == -1 ? "" : fileName.substring(lastDotIndex + 1);
    }

    private String buildOutputFileName(String requestedName, String targetFormat) {
        String extension = targetFormat.toLowerCase();
        String baseName = requestedName == null || requestedName.isBlank()
                ? UUID.randomUUID().toString()
                : requestedName.trim();
        baseName = baseName.replaceAll("\\.[^.]+$", "");
        baseName = baseName.replaceAll("[^\\p{L}\\p{N}._-]", "_");
        if (baseName.isBlank()) {
            baseName = UUID.randomUUID().toString();
        }
        return baseName + "." + extension;
    }

    private void convertFile(Path inputPath, Path outputPath, String sourceFormat, String targetFormat) throws IOException, TikaException, SAXException {
        String source = sourceFormat.toLowerCase();
        String target = targetFormat.toLowerCase();

        if (!allowedExtensions.contains(source)) {
            throw new FileProcessingException("Unsupported source format: " + sourceFormat);
        }
        if (!TARGET_FORMATS.contains(target)) {
            throw new FileProcessingException("Unsupported target format: " + targetFormat);
        }

        if (source.equals(target)) {
            Files.copy(inputPath, outputPath);
            return;
        }

        if (libreOfficeConverterService.supports(source, target)) {
            libreOfficeConverterService.convert(inputPath, outputPath, target);
            return;
        }

        if ("pdf".equals(source) && "docx".equals(target)) {
            boolean hasTextLayer = hasExtractableTextLayer(inputPath);
            if (hasTextLayer) {
                Pdf2DocxMicroserviceClient.ConversionAttempt attempt = pdf2DocxMicroserviceClient.convert(inputPath, outputPath);
                if (attempt.success()) {
                    LOGGER.info("PDF to DOCX conversion completed by pdf2docx microservice");
                    return;
                }
                throw new FileProcessingException(
                        "PDF contains editable text, but pdf2docx service failed. "
                                + "Start pdf-converter-service on http://127.0.0.1:8090 and try again. "
                                + "Reason: " + attempt.message()
                );
            }

            Pdf2DocxMicroserviceClient.ConversionAttempt ocrAttempt = pdf2DocxMicroserviceClient.convertScannedPdf(inputPath, outputPath);
            if (ocrAttempt.success()) {
                LOGGER.info("Scanned PDF to DOCX conversion completed by OCR microservice");
                return;
            }
            LOGGER.warning("OCR conversion failed, reason: " + ocrAttempt.message());
            LOGGER.warning("PDF to DOCX conversion is falling back to page images DOCX");
            convertPdfToDocxAsPageImages(inputPath, outputPath);
            return;
        }

        if ("docx".equals(source) && "pdf".equals(target)) {
            convertDocxToPdf(inputPath, outputPath);
            return;
        }

        String text = tikaService.extractText(inputPath);
        writeTextAsFormat(text, outputPath, target);
    }

    private boolean hasExtractableTextLayer(Path inputPath) {
        try {
            String text = tikaService.extractText(inputPath);
            return normalizeExtractedText(text).length() >= PDF_TEXT_LAYER_MIN_CHARS;
        } catch (IOException | TikaException | SAXException e) {
            LOGGER.warning("Could not check PDF text layer: " + e.getMessage());
            return false;
        }
    }

    private String normalizeExtractedText(String text) {
        return text == null ? "" : text.replaceAll("\\s+", "");
    }

    private void writeTextAsFormat(String text, Path outputPath, String targetFormat) throws IOException {
        switch (targetFormat.toLowerCase()) {
            case "txt":
                Files.writeString(outputPath, text, StandardCharsets.UTF_8);
                break;
            case "html":
                writeHtml(text, outputPath);
                break;
            case "docx":
                writeDocx(text, outputPath);
                break;
            case "pdf":
                writePdf(text, outputPath);
                break;
            default:
                throw new FileProcessingException("Unsupported target format: " + targetFormat);
        }
    }

    private void writeHtml(String text, Path outputPath) throws IOException {
        String html = """
                <!doctype html>
                <html lang="ru">
                <head>
                  <meta charset="UTF-8">
                  <title>Converted document</title>
                </head>
                <body>
                <pre>%s</pre>
                </body>
                </html>
                """.formatted(escapeHtml(text));
        Files.writeString(outputPath, html, StandardCharsets.UTF_8);
    }

    private String escapeHtml(String text) {
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private void writeDocx(String text, Path outputPath) throws IOException {
        try (XWPFDocument document = new XWPFDocument();
             OutputStream out = Files.newOutputStream(outputPath)) {
            for (String line : text.split("\\R", -1)) {
                XWPFParagraph paragraph = document.createParagraph();
                XWPFRun run = paragraph.createRun();
                run.setText(line.isBlank() ? " " : line);
            }
            document.write(out);
        }
    }

    private void convertPdfToDocxAsPageImages(Path inputPath, Path outputPath) throws IOException {
        try (PDDocument pdfDocument = PDDocument.load(inputPath.toFile());
             XWPFDocument wordDocument = new XWPFDocument();
             OutputStream out = Files.newOutputStream(outputPath)) {
            if (pdfDocument.getNumberOfPages() == 0) {
                throw new FileProcessingException("PDF does not contain pages");
            }

            PDRectangle firstPageSize = pdfDocument.getPage(0).getMediaBox();
            long pageWidthTwips = Math.round(firstPageSize.getWidth() * 20);
            long pageHeightTwips = Math.round(firstPageSize.getHeight() * 20);
            configureDocxPage(wordDocument, pageWidthTwips, pageHeightTwips);

            PDFRenderer renderer = new PDFRenderer(pdfDocument);
            for (int pageIndex = 0; pageIndex < pdfDocument.getNumberOfPages(); pageIndex++) {
                XWPFParagraph paragraph = wordDocument.createParagraph();
                paragraph.setAlignment(ParagraphAlignment.CENTER);
                paragraph.setSpacingBefore(0);
                paragraph.setSpacingAfter(0);
                paragraph.setSpacingBetween(1.0);

                XWPFRun run = paragraph.createRun();
                if (pageIndex > 0) {
                    run.addBreak(BreakType.PAGE);
                }

                BufferedImage pageImage = renderer.renderImageWithDPI(pageIndex, PDF_TO_DOCX_RENDER_DPI);
                byte[] imageBytes = writeJpeg(pageImage, PDF_TO_DOCX_JPEG_QUALITY);

                PDRectangle pageSize = pdfDocument.getPage(pageIndex).getMediaBox();
                int[] imageSize = fitPageImage(pageSize, pageWidthTwips, pageHeightTwips);
                try (ByteArrayInputStream imageInput = new ByteArrayInputStream(imageBytes)) {
                    run.addPicture(
                            imageInput,
                            Document.PICTURE_TYPE_JPEG,
                            "page-" + (pageIndex + 1) + ".jpg",
                            imageSize[0],
                            imageSize[1]
                    );
                }
            }

            wordDocument.write(out);
        } catch (InvalidFormatException e) {
            throw new FileProcessingException("Error embedding PDF page image into DOCX: " + e.getMessage(), e);
        }
    }

    private void configureDocxPage(XWPFDocument document, long pageWidthTwips, long pageHeightTwips) {
        CTSectPr section = document.getDocument().getBody().isSetSectPr()
                ? document.getDocument().getBody().getSectPr()
                : document.getDocument().getBody().addNewSectPr();
        CTPageSz pageSize = section.isSetPgSz() ? section.getPgSz() : section.addNewPgSz();
        pageSize.setW(BigInteger.valueOf(pageWidthTwips));
        pageSize.setH(BigInteger.valueOf(pageHeightTwips));
        if (pageWidthTwips > pageHeightTwips) {
            pageSize.setOrient(STPageOrientation.LANDSCAPE);
        }

        CTPageMar margins = section.isSetPgMar() ? section.getPgMar() : section.addNewPgMar();
        BigInteger margin = BigInteger.valueOf(PDF_DOCX_MARGIN_TWIPS);
        margins.setTop(margin);
        margins.setRight(margin);
        margins.setBottom(margin);
        margins.setLeft(margin);
    }

    private int[] fitPageImage(PDRectangle pageSize, long documentWidthTwips, long documentHeightTwips) {
        long sourceWidthTwips = Math.round(pageSize.getWidth() * 20);
        long sourceHeightTwips = Math.round(pageSize.getHeight() * 20);
        long availableWidthTwips = Math.max(1, documentWidthTwips - PDF_DOCX_MARGIN_TWIPS * 2);
        long availableHeightTwips = Math.max(1, documentHeightTwips - PDF_DOCX_MARGIN_TWIPS * 2);
        double scale = Math.min(
                (double) availableWidthTwips / sourceWidthTwips,
                (double) availableHeightTwips / sourceHeightTwips
        );

        int widthEmu = (int) Math.round(sourceWidthTwips * scale * EMU_PER_TWIP);
        int heightEmu = (int) Math.round(sourceHeightTwips * scale * EMU_PER_TWIP);
        return new int[]{widthEmu, heightEmu};
    }

    private byte[] writeJpeg(BufferedImage source, float quality) throws IOException {
        BufferedImage rgbImage = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = rgbImage.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, rgbImage.getWidth(), rgbImage.getHeight());
            graphics.drawImage(source, 0, 0, null);
        } finally {
            graphics.dispose();
        }

        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam params = writer.getDefaultWriteParam();
        params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        params.setCompressionQuality(Math.max(0.1f, Math.min(1.0f, quality)));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ImageOutputStream imageOutput = ImageIO.createImageOutputStream(output)) {
            writer.setOutput(imageOutput);
            writer.write(null, new IIOImage(rgbImage, null, null), params);
        } finally {
            writer.dispose();
        }
        return output.toByteArray();
    }

    private void writePdf(String text, Path outputPath) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDFont font = loadPdfFont(document);
            float fontSize = 11;
            float leading = 15;
            float margin = 50;
            PDRectangle pageSize = PDRectangle.A4;
            float maxWidth = pageSize.getWidth() - 2 * margin;

            PDPage page = new PDPage(pageSize);
            document.addPage(page);
            PDPageContentStream content = startPdfPage(document, page, font, fontSize, margin);
            float y = pageSize.getHeight() - margin;

            for (String sourceLine : text.split("\\R", -1)) {
                List<String> lines = wrapLine(sourceLine, font, fontSize, maxWidth);
                for (String line : lines) {
                    if (y <= margin) {
                        content.endText();
                        content.close();
                        page = new PDPage(pageSize);
                        document.addPage(page);
                        content = startPdfPage(document, page, font, fontSize, margin);
                        y = pageSize.getHeight() - margin;
                    }
                    content.showText(line);
                    content.newLineAtOffset(0, -leading);
                    y -= leading;
                }
            }

            content.endText();
            content.close();
            document.save(outputPath.toFile());
        }
    }

    private PDPageContentStream startPdfPage(PDDocument document, PDPage page, PDFont font, float fontSize, float margin)
            throws IOException {
        PDPageContentStream content = new PDPageContentStream(document, page);
        content.beginText();
        content.setFont(font, fontSize);
        content.newLineAtOffset(margin, page.getMediaBox().getHeight() - margin);
        return content;
    }

    private PDFont loadPdfFont(PDDocument document) throws IOException {
        List<Path> candidates = Arrays.asList(
                Paths.get(System.getenv("WINDIR") == null ? "" : System.getenv("WINDIR"), "Fonts", "arial.ttf"),
                Paths.get("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"),
                Paths.get("/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf")
        );
        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return PDType0Font.load(document, candidate.toFile());
            }
        }
        return PDType1Font.HELVETICA;
    }

    private List<String> wrapLine(String line, PDFont font, float fontSize, float maxWidth) throws IOException {
        if (line.isBlank()) {
            return List.of(" ");
        }

        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : line.split("\\s+")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (getTextWidth(candidate, font, fontSize) <= maxWidth) {
                current = new StringBuilder(candidate);
            } else {
                if (!current.isEmpty()) {
                    lines.add(current.toString());
                }
                current = new StringBuilder(word);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }

    private float getTextWidth(String text, PDFont font, float fontSize) throws IOException {
        return font.getStringWidth(text) / 1000 * fontSize;
    }

    private void convertDocxToPdf(Path inputPath, Path outputPath) throws IOException {
        try (XWPFDocument document = new XWPFDocument(Files.newInputStream(inputPath))) {
            PdfOptions options = PdfOptions.create();
            try (FileOutputStream out = new FileOutputStream(outputPath.toFile())) {
                PdfConverter.getInstance().convert(document, out, options);
            }
        }
    }

    private synchronized void saveHistoryEntry(ConversionResponse response) throws IOException {
        String username = getCurrentUsername();
        List<ConversionResponse> history = new ArrayList<>(getConversionHistory(username));
        history.add(response);
        writeHistory(username, history);
    }

    private void writeHistory(String username, List<ConversionResponse> history) throws IOException {
        Path historyPath = getHistoryPath(username);
        Files.createDirectories(historyPath.getParent());
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(historyPath.toFile(), history);
    }

    private Path getUploadPath() throws IOException {
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }
        return uploadPath;
    }

    private Path getUserUploadPath(String username) throws IOException {
        Path userPath = getUploadPath().resolve("users").resolve(safePathName(username));
        if (!Files.exists(userPath)) {
            Files.createDirectories(userPath);
        }
        return userPath;
    }

    private Path getHistoryPath(String username) throws IOException {
        return getUserUploadPath(username).resolve("conversions-history.json");
    }

    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new FileProcessingException("Authentication is required");
        }
        return authentication.getName();
    }

    private String safePathName(String value) {
        return value.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private String buildDownloadUrl(String username, String fileName) {
        return "/api/files/users/"
                + UriUtils.encodePathSegment(safePathName(username), StandardCharsets.UTF_8)
                + "/"
                + UriUtils.encodePathSegment(fileName, StandardCharsets.UTF_8);
    }
}
