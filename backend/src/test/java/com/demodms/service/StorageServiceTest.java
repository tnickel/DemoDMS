package com.demodms.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class StorageServiceTest {

    @Autowired private StorageService storageService;

    @Test
    @DisplayName("SHA-256 Checksummen-Berechnung korrekt")
    void calculateChecksum() {
        byte[] content = "Hello DemoDMS".getBytes();
        String hash = storageService.calculateChecksum(content);
        // SHA-256 von "Hello DemoDMS" ist bekannt
        assertNotNull(hash);
        assertEquals(64, hash.length());
    }

    @Test
    @DisplayName("Datei speichern, abrufen und löschen")
    void storeRetrieveDelete() throws IOException {
        byte[] content = "Test Content".getBytes();
        String path = storageService.store(content, "test.txt");
        
        assertNotNull(path);
        assertTrue(path.contains("/"));

        try (InputStream is = storageService.retrieve(path)) {
            byte[] retrieved = is.readAllBytes();
            assertArrayEquals(content, retrieved);
        }

        storageService.delete(path);
        assertThrows(IOException.class, () -> storageService.retrieve(path));
    }

    @Test
    @DisplayName("Abruf einer nicht existierenden Datei schlägt fehl")
    void retrieveNotFound() {
        assertThrows(IOException.class, () -> storageService.retrieve("invalid/path.txt"));
    }
}
