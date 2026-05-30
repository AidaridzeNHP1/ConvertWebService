package com.convertservice.service;

import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TikaService {
    private final Tika tika = new Tika();
    private final Parser parser = new AutoDetectParser();

    public String detectMimeType(Path filePath) throws IOException {
        return tika.detect(filePath.toFile());
    }

    public String extractText(Path filePath) throws IOException, TikaException, SAXException {
        try (InputStream stream = Files.newInputStream(filePath)) {
            BodyContentHandler handler = new BodyContentHandler(-1);
            Metadata metadata = new Metadata();
            ParseContext context = new ParseContext();
            
            parser.parse(stream, handler, metadata, context);
            return handler.toString().trim();
        }
    }

    public Map<String, String> extractMetadata(Path filePath) throws IOException, TikaException, SAXException {
        try (InputStream stream = Files.newInputStream(filePath)) {
            BodyContentHandler handler = new BodyContentHandler(-1);
            Metadata metadata = new Metadata();
            ParseContext context = new ParseContext();
            
            parser.parse(stream, handler, metadata, context);
            
            Map<String, String> metadataMap = new HashMap<>();
            for (String name : metadata.names()) {
                metadataMap.put(name, metadata.get(name));
            }
            return metadataMap;
        }
    }

    public boolean isTextBased(String mimeType) {
        return mimeType.startsWith("text/") ||
               mimeType.equals("application/pdf") ||
               mimeType.equals("application/epub+zip") ||
               mimeType.equals("application/msword") ||
               mimeType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
    }
} 
