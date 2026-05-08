package com.demodms.controller;

import com.demodms.model.*;
import com.demodms.security.SecurityUtils;
import com.demodms.service.AclService;
import com.demodms.service.FolderService;
import com.demodms.util.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/folders")
@RequiredArgsConstructor
@Tag(name = "Folders", description = "Ordnerverwaltung")
public class FolderController {

    private final FolderService folderService;
    private final AclService aclService;

    @GetMapping
    @Operation(summary = "Root-Ordner auflisten")
    public ResponseEntity<List<Map<String, Object>>> roots() {
        UUID userId = SecurityUtils.getCurrentUserId();
        var folders = folderService.getRootFolders().stream()
            .filter(f -> aclService.hasPermission(userId, f.getId(), AclObjectType.FOLDER, AclPermission.READ))
            .map(this::toMap).toList();
        return ResponseEntity.ok(folders);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ordner-Details")
    public ResponseEntity<Map<String, Object>> get(@PathVariable UUID id) {
        checkRead(id);
        return ResponseEntity.ok(toMap(folderService.getById(id)));
    }

    @GetMapping("/{id}/children")
    @Operation(summary = "Unterordner und Dokumente auflisten")
    public ResponseEntity<List<Map<String, Object>>> children(@PathVariable UUID id) {
        checkRead(id);
        var children = folderService.getChildren(id).stream()
            .filter(f -> aclService.hasPermission(SecurityUtils.getCurrentUserId(), f.getId(), AclObjectType.FOLDER, AclPermission.READ))
            .map(this::toMap).toList();
        return ResponseEntity.ok(children);
    }

    @PostMapping
    @Operation(summary = "Ordner erstellen")
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        UUID userId = SecurityUtils.getCurrentUserId();
        String name = (String) body.get("name");
        UUID parentId = body.get("parentId") != null ? UUID.fromString((String) body.get("parentId")) : null;
        if (parentId != null) {
            if (!aclService.hasPermission(userId, parentId, AclObjectType.FOLDER, AclPermission.WRITE))
                throw ApiException.forbidden("Keine Schreibrechte auf Parent-Ordner.");
        }
        Folder folder = folderService.create(name, parentId, userId);
        aclService.grantPermission(folder.getId(), AclObjectType.FOLDER, userId, AclPrincipalType.USER, AclPermission.ADMIN);
        aclService.grantPermission(folder.getId(), AclObjectType.FOLDER, userId, AclPrincipalType.USER, AclPermission.READ);
        aclService.grantPermission(folder.getId(), AclObjectType.FOLDER, userId, AclPrincipalType.USER, AclPermission.WRITE);
        aclService.grantPermission(folder.getId(), AclObjectType.FOLDER, userId, AclPrincipalType.USER, AclPermission.DELETE);
        return ResponseEntity.status(HttpStatus.CREATED).body(toMap(folder));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Ordner umbenennen")
    public ResponseEntity<Map<String, Object>> rename(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        if (!aclService.hasPermission(SecurityUtils.getCurrentUserId(), id, AclObjectType.FOLDER, AclPermission.WRITE))
            throw ApiException.forbidden("Keine Schreibrechte.");
        return ResponseEntity.ok(toMap(folderService.rename(id, body.get("name"), SecurityUtils.getCurrentUserId())));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Ordner löschen (nur wenn leer)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (!aclService.hasPermission(SecurityUtils.getCurrentUserId(), id, AclObjectType.FOLDER, AclPermission.DELETE))
            throw ApiException.forbidden("Keine Löschrechte.");
        folderService.delete(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }

    private void checkRead(UUID folderId) {
        if (!aclService.hasPermission(SecurityUtils.getCurrentUserId(), folderId, AclObjectType.FOLDER, AclPermission.READ))
            throw ApiException.forbidden("Keine Leserechte.");
    }

    private Map<String, Object> toMap(Folder f) {
        return Map.of("id", f.getId(), "name", f.getName(),
            "hasParent", f.getParent() != null, "createdAt", f.getCreatedAt().toString());
    }
}
