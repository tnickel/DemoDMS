package com.demodms.service;

import com.demodms.model.*;
import com.demodms.repository.AclEntryRepository;
import com.demodms.repository.DocumentRepository;
import com.demodms.repository.FolderRepository;
import com.demodms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * ACL-Service – KRITISCHE Komponente.
 * Prüft bei JEDEM Zugriff ob der Nutzer (direkt oder über Gruppe)
 * die benötigte Berechtigung hat. Unterstützt Vererbung über die Ordner-Hierarchie.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AclService {

    private final AclEntryRepository aclEntryRepository;
    private final UserRepository userRepository;
    private final FolderRepository folderRepository;
    private final DocumentRepository documentRepository;

    /**
     * Prüft ob ein Nutzer die angegebene Berechtigung auf ein Objekt hat.
     * Prüfkette:
     * 1. Direkte User-ACL auf dem Objekt
     * 2. Gruppen-ACL auf dem Objekt
     * 3. Vererbung: Ordner-Hierarchie nach oben (parent → parent → ...)
     * 4. Explizite Ablehnung (granted=false) überschreibt Vererbung
     */
    @Transactional(readOnly = true)
    public boolean hasPermission(UUID userId, UUID objectId, AclObjectType objectType, AclPermission permission) {
        List<UUID> principalIds = getPrincipalIds(userId);

        // Prüfe direkt auf dem Objekt
        Boolean directResult = checkAclEntries(objectId, objectType, principalIds, permission);
        if (directResult != null) {
            return directResult;
        }

        // Vererbung: Ordner-Hierarchie nach oben traversieren
        UUID currentFolderId = getParentFolderId(objectId, objectType);
        while (currentFolderId != null) {
            Boolean inheritedResult = checkAclEntries(currentFolderId, AclObjectType.FOLDER, principalIds, permission);
            if (inheritedResult != null) {
                return inheritedResult;
            }
            // Eine Ebene hoch
            Optional<Folder> parentFolder = folderRepository.findById(currentFolderId);
            currentFolderId = parentFolder.map(f -> f.getParent() != null ? f.getParent().getId() : null).orElse(null);
        }

        // Keine Berechtigung gefunden
        return false;
    }

    /**
     * Gibt alle Dokument-IDs zurück, auf die der Nutzer Leserechte hat.
     * Wird für die RAG-Pipeline in Stufe 2 benötigt (Zero Hallucination Risk).
     */
    @Transactional(readOnly = true)
    public List<UUID> getAccessibleDocumentIds(UUID userId) {
        List<UUID> principalIds = getPrincipalIds(userId);
        // Direkte Berechtigungen auf Dokumente
        List<UUID> directDocIds = aclEntryRepository.findAccessibleObjectIds(
            AclObjectType.DOCUMENT, principalIds, AclPermission.READ);

        // Berechtigungen über Ordner (Vererbung)
        List<UUID> folderIds = aclEntryRepository.findAccessibleObjectIds(
            AclObjectType.FOLDER, principalIds, AclPermission.READ);

        // Alle Dokumente in berechtigten Ordnern sammeln
        List<UUID> allDocIds = new ArrayList<>(directDocIds);
        for (UUID folderId : folderIds) {
            collectDocumentIdsRecursive(folderId, allDocIds);
        }

        return allDocIds.stream().distinct().toList();
    }

    /**
     * Erteilt eine Berechtigung.
     */
    @Transactional
    public AclEntry grantPermission(UUID objectId, AclObjectType objectType,
                                     UUID principalId, AclPrincipalType principalType,
                                     AclPermission permission) {
        AclEntry entry = AclEntry.builder()
            .objectId(objectId)
            .objectType(objectType)
            .principalId(principalId)
            .principalType(principalType)
            .permission(permission)
            .granted(true)
            .build();
        log.info("ACL erteilt: {} {} auf {} {} für {} {}",
            permission, "granted", objectType, objectId, principalType, principalId);
        return aclEntryRepository.save(entry);
    }

    /**
     * Entzieht eine Berechtigung explizit (setzt granted=false).
     */
    @Transactional
    public AclEntry denyPermission(UUID objectId, AclObjectType objectType,
                                    UUID principalId, AclPrincipalType principalType,
                                    AclPermission permission) {
        AclEntry entry = AclEntry.builder()
            .objectId(objectId)
            .objectType(objectType)
            .principalId(principalId)
            .principalType(principalType)
            .permission(permission)
            .granted(false)
            .build();
        log.info("ACL entzogen: {} {} auf {} {} für {} {}",
            permission, "denied", objectType, objectId, principalType, principalId);
        return aclEntryRepository.save(entry);
    }

    /**
     * Löscht einen ACL-Eintrag.
     */
    @Transactional
    public void removePermission(UUID aclEntryId) {
        aclEntryRepository.deleteById(aclEntryId);
    }

    /**
     * Gibt alle ACL-Einträge für ein Objekt zurück.
     */
    @Transactional(readOnly = true)
    public List<AclEntry> getAclEntries(UUID objectId, AclObjectType objectType) {
        return aclEntryRepository.findByObjectIdAndObjectType(objectId, objectType);
    }

    // ── Private Hilfsmethoden ──

    /**
     * Ermittelt alle Principal-IDs eines Nutzers (eigene ID + alle Gruppen-IDs).
     */
    private List<UUID> getPrincipalIds(UUID userId) {
        List<UUID> ids = new ArrayList<>();
        ids.add(userId);
        userRepository.findById(userId).ifPresent(user -> {
            user.getGroups().forEach(group -> ids.add(group.getId()));
        });
        return ids;
    }

    /**
     * Prüft ACL-Einträge auf einem Objekt für gegebene Principals.
     * @return true = berechtigt, false = explizit abgelehnt, null = keine Einträge gefunden
     */
    private Boolean checkAclEntries(UUID objectId, AclObjectType objectType,
                                     List<UUID> principalIds, AclPermission permission) {
        List<AclEntry> entries = aclEntryRepository.findByObjectAndPrincipalsAndPermission(
            objectId, objectType, principalIds, permission);

        if (entries.isEmpty()) {
            return null; // Keine Einträge → weiter in Hierarchie
        }

        // Explizite Ablehnung hat Vorrang
        for (AclEntry entry : entries) {
            if (!entry.getGranted()) {
                return false;
            }
        }

        // Mindestens ein Grant gefunden
        return true;
    }

    /**
     * Ermittelt die Parent-Folder-ID für ein Objekt.
     */
    private UUID getParentFolderId(UUID objectId, AclObjectType objectType) {
        if (objectType == AclObjectType.FOLDER) {
            return folderRepository.findById(objectId)
                .map(f -> f.getParent() != null ? f.getParent().getId() : null)
                .orElse(null);
        } else if (objectType == AclObjectType.DOCUMENT) {
            return documentRepository.findById(objectId)
                .map(d -> d.getFolder() != null ? d.getFolder().getId() : null)
                .orElse(null);
        }
        return null;
    }

    /**
     * Sammelt rekursiv alle Dokument-IDs in einem Ordner und seinen Unterordnern.
     */
    private void collectDocumentIdsRecursive(UUID folderId, List<UUID> docIds) {
        // Dokumente in diesem Ordner laden
        documentRepository.findByFolderId(folderId).forEach(d -> docIds.add(d.getId()));
        
        List<Folder> children = folderRepository.findByParentId(folderId);
        for (Folder child : children) {
            collectDocumentIdsRecursive(child.getId(), docIds);
        }
    }
}
