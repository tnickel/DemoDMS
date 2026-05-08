package com.demodms.config;

import com.demodms.model.*;
import com.demodms.repository.*;
import com.demodms.service.AclService;
import com.demodms.service.ConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final GroupRepository groupRepository;
    private final FolderRepository folderRepository;
    private final HotFolderRepository hotFolderRepository;
    private final PasswordEncoder passwordEncoder;
    private final AclService aclService;
    private final ConfigService configService;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Datenbank enthält bereits Daten – Seeding übersprungen.");
            return;
        }
        log.info("Seed-Daten werden angelegt...");

        // Admin-User
        User admin = userRepository.save(User.builder()
            .username("admin").email("admin@demodms.local")
            .passwordHash(passwordEncoder.encode("admin123")).isActive(true).build());

        // Test-User
        User testUser = userRepository.save(User.builder()
            .username("benutzer").email("benutzer@demodms.local")
            .passwordHash(passwordEncoder.encode("benutzer123")).isActive(true).build());

        // Gruppen
        UserGroup admins = groupRepository.save(UserGroup.builder()
            .name("Administratoren").description("Voller Systemzugriff").build());
        UserGroup users = groupRepository.save(UserGroup.builder()
            .name("Benutzer").description("Standard-Benutzergruppe").build());

        admin.getGroups().add(admins);
        admin.getGroups().add(users);
        testUser.getGroups().add(users);
        userRepository.save(admin);
        userRepository.save(testUser);

        // Root-Ordner
        Folder dokumente = folderRepository.save(Folder.builder().name("Dokumente").createdBy(admin).build());
        Folder vertraege = folderRepository.save(Folder.builder().name("Verträge").createdBy(admin).build());
        Folder rechnungen = folderRepository.save(Folder.builder().name("Rechnungen").createdBy(admin).build());

        // ACL: Administratoren-Gruppe hat überall ADMIN-Rechte
        for (Folder f : new Folder[]{dokumente, vertraege, rechnungen}) {
            aclService.grantPermission(f.getId(), AclObjectType.FOLDER, admins.getId(), AclPrincipalType.GROUP, AclPermission.ADMIN);
            aclService.grantPermission(f.getId(), AclObjectType.FOLDER, admins.getId(), AclPrincipalType.GROUP, AclPermission.READ);
            aclService.grantPermission(f.getId(), AclObjectType.FOLDER, admins.getId(), AclPrincipalType.GROUP, AclPermission.WRITE);
            aclService.grantPermission(f.getId(), AclObjectType.FOLDER, admins.getId(), AclPrincipalType.GROUP, AclPermission.DELETE);
        }

        // Benutzer-Gruppe: Lesen auf Dokumente, Lesen+Schreiben auf Rechnungen
        aclService.grantPermission(dokumente.getId(), AclObjectType.FOLDER, users.getId(), AclPrincipalType.GROUP, AclPermission.READ);
        aclService.grantPermission(rechnungen.getId(), AclObjectType.FOLDER, users.getId(), AclPrincipalType.GROUP, AclPermission.READ);
        aclService.grantPermission(rechnungen.getId(), AclObjectType.FOLDER, users.getId(), AclPrincipalType.GROUP, AclPermission.WRITE);

        log.info("Seed-Daten erfolgreich angelegt: admin/admin123, benutzer/benutzer123");
        // LLM Defaults
        if (configService.getConfig("OPENROUTER_MODEL", null) == null) {
            configService.setConfig("OPENROUTER_MODEL", "google/gemini-2.0-flash-lite:preview");
        }
    }
}
