package com.demodms.controller;

import com.demodms.model.*;
import com.demodms.security.SecurityUtils;
import com.demodms.service.AclService;
import com.demodms.service.DocumentService;
import com.demodms.util.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Dokumentenverwaltung")
public class DocumentController {

    private final DocumentService documentService;
    private final AclService aclService;

    @GetMapping
    @Operation(summary = "Dokumente auflisten (ACL-gefiltert)")
    public ResponseEntity<List<Map<String, Object>>> list(@RequestParam(required = false) UUID folderId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        List<Document> docs = documentService.getByFolder(folderId);
        List<Map<String, Object>> filtered = docs.stream()
            .filter(d -> aclService.hasPermission(userId, d.getId(), AclObjectType.DOCUMENT, AclPermission.READ)
                || (d.getFolder() != null && aclService.hasPermission(userId, d.getFolder().getId(), AclObjectType.FOLDER, AclPermission.READ)))
            .map(this::toMap).toList();
        return ResponseEntity.ok(filtered);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Dokument-Details abrufen")
    public ResponseEntity<Map<String, Object>> get(@PathVariable UUID id) {
        checkRead(id);
        return ResponseEntity.ok(toMap(documentService.getById(id)));
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Dokument herunterladen")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID id) throws IOException {
        checkRead(id);
        Document doc = documentService.getById(id);
        InputStream is = documentService.getFileContent(id);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(doc.getMimeType()))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getTitle() + "\"")
            .body(new InputStreamResource(is));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Dokument hochladen")
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) UUID folderId,
            @RequestPart MultipartFile file) throws IOException {
        UUID userId = SecurityUtils.getCurrentUserId();
        if (folderId != null) checkWrite(folderId, AclObjectType.FOLDER);
        Document doc = documentService.create(title, description, file, userId, folderId);
        // Auto-grant ADMIN to creator
        aclService.grantPermission(doc.getId(), AclObjectType.DOCUMENT, userId, AclPrincipalType.USER, AclPermission.ADMIN);
        aclService.grantPermission(doc.getId(), AclObjectType.DOCUMENT, userId, AclPrincipalType.USER, AclPermission.READ);
        aclService.grantPermission(doc.getId(), AclObjectType.DOCUMENT, userId, AclPrincipalType.USER, AclPermission.WRITE);
        aclService.grantPermission(doc.getId(), AclObjectType.DOCUMENT, userId, AclPrincipalType.USER, AclPermission.DELETE);
        return ResponseEntity.status(HttpStatus.CREATED).body(toMap(doc));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Neue Dokumentversion hochladen")
    public ResponseEntity<Map<String, Object>> update(@PathVariable UUID id,
            @RequestPart MultipartFile file,
            @RequestParam(required = false) String comment) throws IOException {
        checkWrite(id, AclObjectType.DOCUMENT);
        Document doc = documentService.update(id, file, comment, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(toMap(doc));
    }

    @PatchMapping("/{id}/lock")
    @Operation(summary = "Dokument als revisionssicher markieren (GoBD)")
    public ResponseEntity<Map<String, Object>> lock(@PathVariable UUID id) {
        checkAdmin(id);
        Document doc = documentService.markRevisionSafe(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(toMap(doc));
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "Versionshistorie abrufen")
    public ResponseEntity<List<Map<String, Object>>> versions(@PathVariable UUID id) {
        checkRead(id);
        var versions = documentService.getVersions(id);
        return ResponseEntity.ok(versions.stream().map(v -> Map.<String, Object>of(
            "id", v.getId(), "version", v.getVersionNumber(),
            "checksum", v.getChecksumSha256(), "size", v.getSizeBytes(),
            "comment", v.getChangeComment() != null ? v.getChangeComment() : "",
            "createdAt", v.getCreatedAt().toString()
        )).toList());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Dokument löschen")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        checkDelete(id);
        documentService.delete(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }

    // ── ACL-Checks ──
    private void checkRead(UUID docId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        if (!aclService.hasPermission(userId, docId, AclObjectType.DOCUMENT, AclPermission.READ))
            throw ApiException.forbidden("Keine Leserechte.");
    }
    private void checkWrite(UUID objId, AclObjectType type) {
        UUID userId = SecurityUtils.getCurrentUserId();
        if (!aclService.hasPermission(userId, objId, type, AclPermission.WRITE))
            throw ApiException.forbidden("Keine Schreibrechte.");
    }
    private void checkDelete(UUID docId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        if (!aclService.hasPermission(userId, docId, AclObjectType.DOCUMENT, AclPermission.DELETE))
            throw ApiException.forbidden("Keine Löschrechte.");
    }
    private void checkAdmin(UUID docId) {
        UUID userId = SecurityUtils.getCurrentUserId();
        if (!aclService.hasPermission(userId, docId, AclObjectType.DOCUMENT, AclPermission.ADMIN))
            throw ApiException.forbidden("Keine Admin-Rechte.");
    }

    private Map<String, Object> toMap(Document d) {
        return Map.of("id", d.getId(), "title", d.getTitle(),
            "mimeType", d.getMimeType(), "size", d.getSizeBytes(),
            "version", d.getCurrentVersion(), "revisionSafe", d.getIsRevisionSafe(),
            "checksum", d.getChecksumSha256(), "createdAt", d.getCreatedAt().toString());
    }
}
