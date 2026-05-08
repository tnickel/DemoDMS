package com.demodms.controller;

import com.demodms.dto.AclRequest;
import com.demodms.model.*;
import com.demodms.security.SecurityUtils;
import com.demodms.service.AclService;
import com.demodms.service.AuditService;
import com.demodms.util.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/acl")
@RequiredArgsConstructor
@Tag(name = "ACL", description = "Berechtigungsverwaltung")
public class AclController {

    private final AclService aclService;
    private final AuditService auditService;

    @GetMapping("/{objectType}/{objectId}")
    @Operation(summary = "ACL-Einträge für ein Objekt anzeigen")
    public ResponseEntity<List<Map<String, Object>>> get(
            @PathVariable AclObjectType objectType, @PathVariable UUID objectId) {
        checkAdmin(objectId, objectType);
        var entries = aclService.getAclEntries(objectId, objectType);
        return ResponseEntity.ok(entries.stream().map(e -> Map.<String, Object>of(
            "id", e.getId(), "principalId", e.getPrincipalId(),
            "principalType", e.getPrincipalType(), "permission", e.getPermission(),
            "granted", e.getGranted()
        )).toList());
    }

    @PostMapping("/{objectType}/{objectId}")
    @Operation(summary = "Berechtigung erteilen oder entziehen")
    public ResponseEntity<Map<String, Object>> grant(
            @PathVariable AclObjectType objectType, @PathVariable UUID objectId,
            @Valid @RequestBody AclRequest req) {
        checkAdmin(objectId, objectType);
        AclEntry entry;
        if (req.granted()) {
            entry = aclService.grantPermission(objectId, objectType, req.principalId(), req.principalType(), req.permission());
        } else {
            entry = aclService.denyPermission(objectId, objectType, req.principalId(), req.principalType(), req.permission());
        }
        auditService.log(SecurityUtils.getCurrentUserId(), "acl_change", objectType.name(), objectId,
            Map.of("principal", req.principalId(), "permission", req.permission(), "granted", req.granted()), null);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", entry.getId(), "granted", entry.getGranted()));
    }

    @DeleteMapping("/{objectType}/{objectId}/{aclEntryId}")
    @Operation(summary = "ACL-Eintrag löschen")
    public ResponseEntity<Void> delete(@PathVariable AclObjectType objectType,
            @PathVariable UUID objectId, @PathVariable UUID aclEntryId) {
        checkAdmin(objectId, objectType);
        aclService.removePermission(aclEntryId);
        auditService.log(SecurityUtils.getCurrentUserId(), "acl_delete", objectType.name(), objectId);
        return ResponseEntity.noContent().build();
    }

    private void checkAdmin(UUID objectId, AclObjectType objectType) {
        if (!aclService.hasPermission(SecurityUtils.getCurrentUserId(), objectId, objectType, AclPermission.ADMIN))
            throw ApiException.forbidden("Keine Admin-Rechte für Berechtigungsverwaltung.");
    }
}
