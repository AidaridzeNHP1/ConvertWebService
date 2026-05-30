package com.convertservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.libreoffice")
public class LibreOfficeProperties {
    private boolean enabled = true;
    private String path = "C:/Program Files/LibreOffice/program/soffice.exe";
    private int timeoutSeconds = 60;
    private String tempDir = "./tmp/libreoffice";
    private Pdf pdf = new Pdf();

    @Getter
    @Setter
    public static class Pdf {
        private String filter = "writer_pdf_Export";
        private int imageQuality = 95;
        private boolean reduceImageResolution = false;
        private int maxImageResolution = 300;
        private boolean useTaggedPdf = true;
        private boolean exportBookmarks = true;
        private boolean embedStandardFonts = true;
        private boolean usePdfA = false;
    }
}
