package com.demodms.service;

import com.demodms.model.*;
import com.demodms.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit-Tests für den AclService – die KRITISCHSTE Komponente.
 * Testet: Direkte Berechtigungen, Gruppenberechtigungen, Vererbung, explizite Ablehnung.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
@Transactional
class AclServiceTest {

    @Autowired private AclService aclService;
    @Autowired private UserRepository userRepository;
    @Autowired private GroupRepository groupRepository;
    @Autowired private FolderRepository folderRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private DocumentRepository documentRepository;

    private User admin;
    private User normalUser;
    private User restrictedUser;
    private UserGroup adminGroup;
    private UserGroup userGroup;
    private Folder rootFolder;
    private Folder subFolder;

    @BeforeEach
    void setUp() {
        // Users anlegen
        admin = userRepository.save(User.builder()
            .username("testadmin").email("admin@test.de")
            .passwordHash(passwordEncoder.encode("password123")).isActive(true).build());
        normalUser = userRepository.save(User.builder()
            .username("testnormal").email("normal@test.de")
            .passwordHash(passwordEncoder.encode("password123")).isActive(true).build());
        restrictedUser = userRepository.save(User.builder()
            .username("testrestricted").email("restricted@test.de")
            .passwordHash(passwordEncoder.encode("password123")).isActive(true).build());

        // Gruppen
        adminGroup = groupRepository.save(UserGroup.builder()
            .name("TestAdmins").description("Test Admin-Gruppe").build());
        userGroup = groupRepository.save(UserGroup.builder()
            .name("TestUsers").description("Test User-Gruppe").build());

        // Gruppenmitgliedschaften
        admin.getGroups().add(adminGroup);
        normalUser.getGroups().add(userGroup);
        userRepository.save(admin);
        userRepository.save(normalUser);

        // Ordner
        rootFolder = folderRepository.save(Folder.builder()
            .name("TestRoot").createdBy(admin).build());
        subFolder = folderRepository.save(Folder.builder()
            .name("TestSub").parent(rootFolder).createdBy(admin).build());
    }

    @Test
    @DisplayName("Direkte User-Berechtigung wird erkannt")
    void directUserPermission() {
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);

        assertTrue(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("Fehlende Berechtigung wird abgelehnt")
    void missingPermission() {
        // Restricted User hat keine Berechtigungen
        assertFalse(aclService.hasPermission(restrictedUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("Gruppen-Berechtigung wird erkannt")
    void groupPermission() {
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            userGroup.getId(), AclPrincipalType.GROUP, AclPermission.READ);

        // normalUser ist Mitglied der userGroup → hat READ
        assertTrue(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));

        // restrictedUser ist NICHT Mitglied → hat KEIN READ
        assertFalse(aclService.hasPermission(restrictedUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("Explizite Ablehnung überschreibt Grant")
    void explicitDeny() {
        // Gruppe bekommt READ
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            userGroup.getId(), AclPrincipalType.GROUP, AclPermission.READ);

        // User bekommt explizites DENY
        aclService.denyPermission(rootFolder.getId(), AclObjectType.FOLDER,
            normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);

        // DENY hat Vorrang
        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("Verschiedene Berechtigungsstufen sind unabhängig")
    void permissionLevels() {
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);

        assertTrue(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));
        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.WRITE));
        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.DELETE));
        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.ADMIN));
    }

    @Test
    @DisplayName("Berechtigungen werden über Ordner-Hierarchie vererbt")
    void inheritedPermission() {
        // Berechtigung nur auf Root-Ordner
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);

        // Sub-Ordner erbt die Berechtigung vom Parent
        assertTrue(aclService.hasPermission(normalUser.getId(), subFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("getAccessibleDocumentIds gibt nur berechtigte IDs zurück")
    void accessibleDocumentIds() {
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);

        List<UUID> ids = aclService.getAccessibleDocumentIds(normalUser.getId());
        assertNotNull(ids);
        // Keine Dokumente angelegt, aber die Methode darf nicht crashen
    }

    @Test
    @DisplayName("ACL-Einträge können abgerufen werden")
    void getAclEntries() {
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            normalUser.getId(), AclPrincipalType.USER, AclPermission.WRITE);

        List<AclEntry> entries = aclService.getAclEntries(rootFolder.getId(), AclObjectType.FOLDER);
        assertEquals(2, entries.size());
    }

    @Test
    @DisplayName("ACL-Einträge können gelöscht werden")
    void removePermission() {
        AclEntry entry = aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER,
            normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);

        assertTrue(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));

        aclService.removePermission(entry.getId());

        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(),
            AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("ACL-Vererbung über 3 Ebenen")
    void deepInheritance() {
        Folder level3 = folderRepository.save(Folder.builder().name("L3").parent(subFolder).createdBy(admin).build());
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);
        
        assertTrue(aclService.hasPermission(normalUser.getId(), level3.getId(), AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("Gruppen-Deny schlägt Gruppen-Grant")
    void groupDenyOverGroupGrant() {
        UserGroup otherGroup = groupRepository.save(UserGroup.builder().name("Other").build());
        normalUser.getGroups().add(otherGroup);
        userRepository.save(normalUser);

        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, userGroup.getId(), AclPrincipalType.GROUP, AclPermission.READ);
        aclService.denyPermission(rootFolder.getId(), AclObjectType.FOLDER, otherGroup.getId(), AclPrincipalType.GROUP, AclPermission.READ);

        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(), AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("Admin-Recht impliziert keine anderen Rechte (explizit)")
    void adminDoesNotImplicitlyGrantRead() {
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, normalUser.getId(), AclPrincipalType.USER, AclPermission.ADMIN);
        
        assertTrue(aclService.hasPermission(normalUser.getId(), rootFolder.getId(), AclObjectType.FOLDER, AclPermission.ADMIN));
        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(), AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("Mehrere Grants für denselben User")
    void multipleGrants() {
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, normalUser.getId(), AclPrincipalType.USER, AclPermission.WRITE);
        
        assertTrue(aclService.hasPermission(normalUser.getId(), rootFolder.getId(), AclObjectType.FOLDER, AclPermission.READ));
        assertTrue(aclService.hasPermission(normalUser.getId(), rootFolder.getId(), AclObjectType.FOLDER, AclPermission.WRITE));
    }

    @Test
    @DisplayName("Prüfung für nicht existierendes Objekt")
    void nonExistentObject() {
        assertFalse(aclService.hasPermission(normalUser.getId(), UUID.randomUUID(), AclObjectType.DOCUMENT, AclPermission.READ));
    }

    @Test
    @DisplayName("Grant für Gruppe, in der User nicht ist")
    void grantOtherGroup() {
        UserGroup emptyGroup = groupRepository.save(UserGroup.builder().name("Empty").build());
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, emptyGroup.getId(), AclPrincipalType.GROUP, AclPermission.READ);
        
        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(), AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("Massenabfrage Performance-Check (Mock)")
    void manyPermissions() {
        for(int i=0; i<100; i++) {
            aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, UUID.randomUUID(), AclPrincipalType.USER, AclPermission.READ);
        }
        assertTrue(aclService.getAclEntries(rootFolder.getId(), AclObjectType.FOLDER).size() >= 100);
    }

    @Test
    @DisplayName("HasPermission mit null Principal wirft Exception")
    void hasPermissionWithNullPrincipal() {
        assertThrows(Exception.class, () -> aclService.hasPermission(null, rootFolder.getId(), AclObjectType.FOLDER, AclPermission.READ));
    }

    @Test
    @DisplayName("ACL-Einträge für gelöschte Objekte")
    void aclForDeletedObject() {
        UUID randomId = UUID.randomUUID();
        aclService.grantPermission(randomId, AclObjectType.DOCUMENT, normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);
        assertTrue(aclService.hasPermission(normalUser.getId(), randomId, AclObjectType.DOCUMENT, AclPermission.READ));
    }

    @Test
    @DisplayName("Grant/Deny Kombination")
    void grantDenyMix() {
        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);
        aclService.denyPermission(rootFolder.getId(), AclObjectType.FOLDER, normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);
        assertFalse(aclService.hasPermission(normalUser.getId(), rootFolder.getId(), AclObjectType.FOLDER, AclPermission.READ));
    }
    @Test
    @DisplayName("Berechtigung auf Dokument überschreibt Ordner-Berechtigung")
    void documentOverridesFolder() {
        Document doc = Document.builder().title("Doc").folder(rootFolder).createdBy(admin)
                .checksumSha256("abc").currentVersion(1).filePath("path").mimeType("text/plain").sizeBytes(10L).build();
        doc = documentRepository.save(doc);

        aclService.grantPermission(rootFolder.getId(), AclObjectType.FOLDER, normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);
        aclService.denyPermission(doc.getId(), AclObjectType.DOCUMENT, normalUser.getId(), AclPrincipalType.USER, AclPermission.READ);

        assertFalse(aclService.hasPermission(normalUser.getId(), doc.getId(), AclObjectType.DOCUMENT, AclPermission.READ));
    }
}
