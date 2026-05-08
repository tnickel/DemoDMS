package com.demodms.service;

import com.demodms.model.*;
import com.demodms.repository.*;
import com.demodms.util.ApiException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests für DocumentService – Versionierung und GoBD-Revisionssicherheit.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
@Transactional
class DocumentServiceTest {

    @Autowired private DocumentService documentService;
    @Autowired private UserRepository userRepository;
    @Autowired private FolderRepository folderRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User testUser;
    private Folder testFolder;

    @BeforeEach
    void setUp() {
        testUser = userRepository.save(User.builder()
            .username("doctest").email("doctest@test.de")
            .passwordHash(passwordEncoder.encode("pass")).isActive(true).build());
        testFolder = folderRepository.save(Folder.builder()
            .name("TestDocs").createdBy(testUser).build());
    }

    @Test
    @DisplayName("Dokument kann erstellt werden mit korrekter Checksumme")
    void createDocument() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "test.txt", "text/plain", "Inhalt der Testdatei".getBytes());

        Document doc = documentService.create("Testdokument", "Beschreibung", file,
            testUser.getId(), testFolder.getId());

        assertNotNull(doc.getId());
        assertEquals("Testdokument", doc.getTitle());
        assertEquals(1, doc.getCurrentVersion());
        assertFalse(doc.getIsRevisionSafe());
        assertNotNull(doc.getChecksumSha256());
        assertEquals(64, doc.getChecksumSha256().length()); // SHA-256 = 64 Hex-Zeichen
    }

    @Test
    @DisplayName("Dokumentversion wird korrekt erhöht")
    void documentVersioning() throws IOException {
        MockMultipartFile v1 = new MockMultipartFile(
            "file", "v1.txt", "text/plain", "Version 1".getBytes());
        Document doc = documentService.create("Versioniert", null, v1,
            testUser.getId(), testFolder.getId());
        assertEquals(1, doc.getCurrentVersion());

        MockMultipartFile v2 = new MockMultipartFile(
            "file", "v2.txt", "text/plain", "Version 2 mit Änderungen".getBytes());
        doc = documentService.update(doc.getId(), v2, "Zweite Version", testUser.getId());
        assertEquals(2, doc.getCurrentVersion());

        var versions = documentService.getVersions(doc.getId());
        assertEquals(2, versions.size());
        assertEquals(2, versions.get(0).getVersionNumber()); // Absteigend sortiert
        assertEquals(1, versions.get(1).getVersionNumber());
    }

    @Test
    @DisplayName("GoBD: Revisionssicheres Dokument kann markiert werden")
    void markRevisionSafe() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "gobd.pdf", "application/pdf", "PDF-Inhalt".getBytes());
        Document doc = documentService.create("GoBD-Test", null, file,
            testUser.getId(), testFolder.getId());

        doc = documentService.markRevisionSafe(doc.getId(), testUser.getId());
        assertTrue(doc.getIsRevisionSafe());
    }

    @Test
    @DisplayName("GoBD: Revisionssicheres Dokument kann nicht aktualisiert werden")
    void cannotUpdateRevisionSafe() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "locked.pdf", "application/pdf", "Original".getBytes());
        Document doc = documentService.create("Locked", null, file,
            testUser.getId(), testFolder.getId());
        documentService.markRevisionSafe(doc.getId(), testUser.getId());

        MockMultipartFile update = new MockMultipartFile(
            "file", "new.pdf", "application/pdf", "Versuch Update".getBytes());

        assertThrows(ApiException.class, () ->
            documentService.update(doc.getId(), update, "Sollte scheitern", testUser.getId()));
    }

    @Test
    @DisplayName("GoBD: Revisionssicheres Dokument kann nicht gelöscht werden")
    void cannotDeleteRevisionSafe() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "nodelete.pdf", "application/pdf", "Nicht löschen".getBytes());
        Document doc = documentService.create("NoDelete", null, file,
            testUser.getId(), testFolder.getId());
        documentService.markRevisionSafe(doc.getId(), testUser.getId());

        assertThrows(ApiException.class, () ->
            documentService.delete(doc.getId(), testUser.getId()));
    }

    @Test
    @DisplayName("GoBD: Doppeltes Markieren als revisionssicher wird abgelehnt")
    void doubleRevisionSafe() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "double.pdf", "application/pdf", "Inhalt".getBytes());
        Document doc = documentService.create("Double", null, file,
            testUser.getId(), testFolder.getId());
        documentService.markRevisionSafe(doc.getId(), testUser.getId());

        assertThrows(ApiException.class, () ->
            documentService.markRevisionSafe(doc.getId(), testUser.getId()));
    }

    @Test
    @DisplayName("Nicht-revisionssicheres Dokument kann gelöscht werden")
    void canDeleteNonRevisionSafe() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "delete.txt", "text/plain", "Kann gelöscht werden".getBytes());
        Document doc = documentService.create("Löschbar", null, file,
            testUser.getId(), testFolder.getId());

        assertDoesNotThrow(() -> documentService.delete(doc.getId(), testUser.getId()));
    }

    @Test
    @DisplayName("Root-Dokumente auflisten")
    void listRootDocuments() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "root.txt", "text/plain", "root content".getBytes());
        documentService.create("RootDoc", null, file, testUser.getId(), null);
        
        var docs = documentService.getByFolder(null);
        assertFalse(docs.isEmpty());
        assertTrue(docs.stream().anyMatch(d -> d.getTitle().equals("RootDoc")));
    }

    @Test
    @DisplayName("Dokumentinhalt abrufen")
    void getDocumentContent() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "content.txt", "text/plain", "Hallo Welt".getBytes());
        Document doc = documentService.create("ContentDoc", null, file, testUser.getId(), testFolder.getId());
        
        try (var is = documentService.getFileContent(doc.getId())) {
            assertEquals("Hallo Welt", new String(is.readAllBytes()));
        }
    }

    @Test
    @DisplayName("Dokument-Versionen sind korrekt sortiert (neueste zuerst)")
    void versionSorting() throws IOException {
        MockMultipartFile v1 = new MockMultipartFile("file", "v1.txt", "text/plain", "v1".getBytes());
        Document doc = documentService.create("SortTest", null, v1, testUser.getId(), testFolder.getId());
        
        MockMultipartFile v2 = new MockMultipartFile("file", "v2.txt", "text/plain", "v2".getBytes());
        documentService.update(doc.getId(), v2, "update", testUser.getId());

        var versions = documentService.getVersions(doc.getId());
        assertEquals(2, versions.get(0).getVersionNumber());
    }

    @Test
    @DisplayName("Checksumme ändert sich bei neuem Inhalt")
    void checksumChanges() throws IOException {
        MockMultipartFile v1 = new MockMultipartFile("file", "v1.txt", "text/plain", "A".getBytes());
        Document doc = documentService.create("CheckTest", null, v1, testUser.getId(), testFolder.getId());
        String hash1 = doc.getChecksumSha256();

        MockMultipartFile v2 = new MockMultipartFile("file", "v2.txt", "text/plain", "B".getBytes());
        doc = documentService.update(doc.getId(), v2, "update", testUser.getId());
        String hash2 = doc.getChecksumSha256();

        assertNotEquals(hash1, hash2);
    }

    @Test
    @DisplayName("Löschen eines nicht existierenden Dokuments schlägt fehl")
    void deleteNotFound() {
        assertThrows(ApiException.class, () -> documentService.delete(UUID.randomUUID(), testUser.getId()));
    }
}
