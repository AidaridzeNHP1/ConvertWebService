package com.convertservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.pdf2docx-service")
public class Pdf2DocxServiceProperties {
    private boolean enabled = true;
    private String url = "http://127.0.0.1:8090";
    private int timeoutSeconds = 90;
    private long minOutputBytes = 1024;
}
