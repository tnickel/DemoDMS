package com.demodms.service;

import com.demodms.model.*;
import com.demodms.repository.*;
import com.demodms.util.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;
    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final com.demodms.repository.AgentAuditLogRepository agentAuditLogRepository;
    private final AuditService auditService;
    private final com.demodms.service.ai.DocumentParserService documentParserService;
    private final com.demodms.service.ai.RagService ragService;

    @Transactional
    public Document create(String title, String description, MultipartFile file,
                           UUID userId, UUID folderId) throws IOException {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User", userId));
        Folder folder = null;
        if (folderId != null) {
            folder = folderRepository.findById(folderId)
                .orElseThrow(() -> ApiException.notFound("Folder", folderId));
        }
        byte[] content = file.getBytes();
        String checksum = storageService.calculateChecksum(content);
        String filePath = storageService.store(content, file.getOriginalFilename());

        Document doc = Document.builder()
            .title(title).description(description).filePath(filePath)
            .mimeType(file.getContentType()).sizeBytes((long) content.length)
            .checksumSha256(checksum).currentVersion(1)
            .createdBy(user).folder(folder).isRevisionSafe(false).build();
        doc = documentRepository.save(doc);

        DocumentVersion v1 = DocumentVersion.builder()
            .document(doc).versionNumber(1).filePath(filePath)
            .checksumSha256(checksum).sizeBytes((long) content.length)
            .createdBy(user).changeComment("Erstversion").build();
        versionRepository.save(v1);

        auditService.log(userId, "create", "DOCUMENT", doc.getId(),
            Map.of("title", title, "size", content.length), null);
        // Async KI-Indexierung starten
        final Document indexedDoc = doc;
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                String text = documentParserService.extractText(new java.io.ByteArrayInputStream(content), file.getOriginalFilename());
                ragService.indexDocument(indexedDoc, text);
            } catch (Exception e) {
                log.error("Fehler bei der KI-Indexierung für Dokument {}", indexedDoc.getId(), e);
            }
        });

        return doc;
    }

    @Transactional
    public Document create(String title, String description, byte[] content, String contentType, String originalFilename,
                           UUID userId, UUID folderId) throws IOException {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User", userId));
        Folder folder = null;
        if (folderId != null) {
            folder = folderRepository.findById(folderId)
                .orElseThrow(() -> ApiException.notFound("Folder", folderId));
        }
        
        String checksum = storageService.calculateChecksum(content);
        String filePath = storageService.store(content, originalFilename);

        Document doc = Document.builder()
            .title(title).description(description).filePath(filePath)
            .mimeType(contentType).sizeBytes((long) content.length)
            .checksumSha256(checksum).currentVersion(1)
            .createdBy(user).folder(folder).isRevisionSafe(false).build();
        doc = documentRepository.save(doc);

        DocumentVersion v1 = DocumentVersion.builder()
            .document(doc).versionNumber(1).filePath(filePath)
            .checksumSha256(checksum).sizeBytes((long) content.length)
            .createdBy(user).changeComment("Erstversion").build();
        versionRepository.save(v1);

        auditService.log(userId, "create", "DOCUMENT", doc.getId(),
            Map.of("title", title, "size", content.length), null);

        // Async KI-Indexierung starten
        final Document indexedDoc2 = doc;
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                String text = documentParserService.extractText(new java.io.ByteArrayInputStream(content), originalFilename);
                ragService.indexDocument(indexedDoc2, text);
            } catch (Exception e) {
                log.error("Fehler bei der KI-Indexierung für Dokument {}", indexedDoc2.getId(), e);
            }
        });

        return doc;
    }

    @Transactional
    public Document update(UUID documentId, MultipartFile file, String comment, UUID userId) throws IOException {
        Document doc = documentRepository.findById(documentId)
            .orElseThrow(() -> ApiException.notFound("Document", documentId));
        if (doc.getIsRevisionSafe()) {
            throw ApiException.gobdViolation("Revisionssicheres Dokument darf nicht verändert werden.");
        }
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User", userId));
        byte[] content = file.getBytes();
        String checksum = storageService.calculateChecksum(content);
        String filePath = storageService.store(content, file.getOriginalFilename());
        int newVersion = doc.getCurrentVersion() + 1;

        DocumentVersion version = DocumentVersion.builder()
            .document(doc).versionNumber(newVersion).filePath(filePath)
            .checksumSha256(checksum).sizeBytes((long) content.length)
            .createdBy(user).changeComment(comment).build();
        versionRepository.save(version);

        doc.setFilePath(filePath);
        doc.setChecksumSha256(checksum);
        doc.setSizeBytes((long) content.length);
        doc.setCurrentVersion(newVersion);
        doc.setMimeType(file.getContentType());
        doc = documentRepository.save(doc);

        auditService.log(userId, "update", "DOCUMENT", doc.getId(),
            Map.of("version", newVersion), null);

        // Async KI-Indexierung starten
        final Document indexedDoc = doc;
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                String text = documentParserService.extractText(new java.io.ByteArrayInputStream(content), file.getOriginalFilename());
                ragService.indexDocument(indexedDoc, text);
            } catch (Exception e) {
                log.error("Fehler bei der KI-Indexierung für Dokument {}", indexedDoc.getId(), e);
            }
        });

        return doc;
    }

    @Transactional(readOnly = true)
    public Document getById(UUID id) {
        return documentRepository.findById(id)
            .orElseThrow(() -> ApiException.notFound("Document", id));
    }

    @Transactional(readOnly = true)
    public InputStream getFileContent(UUID id) throws IOException {
        Document doc = getById(id);
        return storageService.retrieve(doc.getFilePath());
    }

    @Transactional(readOnly = true)
    public List<Document> getByFolder(UUID folderId) {
        if (folderId == null) return documentRepository.findRootDocuments();
        return documentRepository.findByFolderId(folderId);
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return documentRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByFolder(UUID folderId) {
        return documentRepository.countByFolderId(folderId);
    }

    @Transactional(readOnly = true)
    public List<Document> searchAll() {
        return documentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<DocumentVersion> getVersions(UUID documentId) {
        return versionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId);
    }

    @Transactional
    public Document markRevisionSafe(UUID documentId, UUID userId) {
        Document doc = getById(documentId);
        if (doc.getIsRevisionSafe()) {
            throw ApiException.conflict("Dokument ist bereits revisionssicher.");
        }
        doc.setIsRevisionSafe(true);
        doc = documentRepository.save(doc);
        auditService.log(userId, "revision_lock", "DOCUMENT", doc.getId());
        return doc;
    }

    @Transactional
    public void delete(UUID documentId, UUID userId) {
        Document doc = getById(documentId);
        if (doc.getIsRevisionSafe()) {
            auditService.log(userId, "delete_attempt_blocked", "DOCUMENT", documentId);
            throw ApiException.gobdViolation("Revisionssicheres Dokument darf nicht gelöscht werden.");
        }
        try { storageService.delete(doc.getFilePath()); } catch (IOException e) { log.warn("File delete failed", e); }
        agentAuditLogRepository.nullifyDocumentReferences(documentId);
        documentRepository.delete(doc);
        auditService.log(userId, "delete", "DOCUMENT", documentId);
    }
}
