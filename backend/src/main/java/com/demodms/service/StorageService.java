package com.demodms.service;

import com.demodms.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Storage-Service – Abstrahiert den Dateizugriff auf das lokale Dateisystem.
 * In Zukunft austauschbar gegen S3/MinIO über ein Interface.
 */
@Service
@Slf4j
public class StorageService {

    private final Path storagePath;

    public StorageService(AppProperties appProperties) {
        this.storagePath = Paths.get(appProperties.getStorage().getPath()).toAbsolutePath();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(storagePath);
            log.info("Storage-Verzeichnis initialisiert: {}", storagePath);
        } catch (IOException e) {
            throw new RuntimeException("Storage-Verzeichnis konnte nicht erstellt werden: " + storagePath, e);
        }
    }

    /**
     * Speichert eine Datei und gibt den relativen Pfad zurück.
     * Dateien werden in Unterordnern nach den ersten 2 Zeichen der UUID organisiert.
     */
    public String store(byte[] content, String originalFilename) throws IOException {
        String fileId = UUID.randomUUID().toString();
        String subDir = fileId.substring(0, 2);
        String extension = getExtension(originalFilename);
        String storedName = fileId + extension;

        Path targetDir = storagePath.resolve(subDir);
        Files.createDirectories(targetDir);

        Path targetFile = targetDir.resolve(storedName);
        Files.write(targetFile, content);

        log.debug("Datei gespeichert: {}", targetFile);
        return subDir + "/" + storedName;
    }

    /**
     * Liest eine Datei als InputStream.
     */
    public InputStream retrieve(String relativePath) throws IOException {
        Path file = storagePath.resolve(relativePath);
        if (!Files.exists(file)) {
            throw new IOException("Datei nicht gefunden: " + relativePath);
        }
        return Files.newInputStream(file);
    }

    /**
     * Löscht eine Datei.
     */
    public void delete(String relativePath) throws IOException {
        Path file = storagePath.resolve(relativePath);
        Files.deleteIfExists(file);
        log.debug("Datei gelöscht: {}", file);
    }

    /**
     * Berechnet die SHA-256 Checksumme eines Byte-Arrays.
     */
    public String calculateChecksum(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 nicht verfügbar", e);
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.'));
    }
}
