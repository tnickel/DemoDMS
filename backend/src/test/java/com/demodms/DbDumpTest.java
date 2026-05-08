package com.demodms;

import com.demodms.model.*;
import com.demodms.repository.*;
import com.demodms.service.AclService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
public class DbDumpTest {

    @Autowired DocumentRepository documentRepository;
    @Autowired FolderRepository folderRepository;
    @Autowired AclEntryRepository aclEntryRepository;
    @Autowired UserRepository userRepository;
    @Autowired AclService aclService;

    @Test
    public void dumpDb() {
        System.out.println("\n\n=== DATENBANK DUMP START ===");
        
        System.out.println("\n1. Ordner:");
        folderRepository.findAll().forEach(f -> {
            System.out.println(" - " + f.getId() + " | " + f.getName());
        });

        System.out.println("\n2. Dokumente:");
        documentRepository.findAll().forEach(d -> {
            System.out.println(" - " + d.getId() + " | " + d.getTitle() + " | Folder: " + (d.getFolder() != null ? d.getFolder().getId() : "NULL"));
            
            // Check ACL directly!
            User admin = userRepository.findByUsername("admin").get();
            boolean canRead = aclService.hasPermission(admin.getId(), d.getId(), AclObjectType.DOCUMENT, AclPermission.READ);
            System.out.println("   --> Admin can read: " + canRead);
        });

        System.out.println("\n3. ACL Entries:");
        aclEntryRepository.findAll().forEach(a -> {
            System.out.println(" - Obj: " + a.getObjectId() + " (" + a.getObjectType() + ") | Principal: " + a.getPrincipalId() + " | " + a.getPermission() + " | Granted: " + a.getGranted());
        });

        System.out.println("=== DATENBANK DUMP ENDE ===\n\n");
    }
}
