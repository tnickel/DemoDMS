package com.demodms.service.ai;

import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;

import java.io.InputStream;

/**
 * Parst Dokumente (PDF, TXT, Word, etc.) in reinen Text für die Vektordatenbank.
 */
@Service
@Slf4j
public class DocumentParserService {

    private final Tika tika;

    public DocumentParserService() {
        this.tika = new Tika();
        // Tika limitiert standardmäßig die Extraction, wir setzen max String Length auf -1 (unbegrenzt)
        this.tika.setMaxStringLength(-1);
    }

    /**
     * Extrahiert Text aus einem InputStream.
     */
    public String extractText(InputStream inputStream, String filename) {
        try {
            log.debug("Extrahiere Text aus Dokument: {}", filename);
            String text = tika.parseToString(inputStream);
            return text != null ? text.trim() : "";
        } catch (Exception e) {
            log.error("Fehler bei der Textextraktion für {}: {}", filename, e.getMessage());
            return "";
        }
    }
}
