package com.demodms;

import com.demodms.model.*;
import com.demodms.repository.*;
import com.demodms.service.AclService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
public class FixAclTest {

    @Autowired DocumentRepository documentRepository;
    @Autowired UserRepository userRepository;
    @Autowired AclService aclService;

    @Test
    public void fixDb() {
        System.out.println("FIXING ACL...");
        User admin = userRepository.findByUsername("admin").get();
        documentRepository.findAll().forEach(d -> {
            System.out.println("Fixing doc: " + d.getId());
            aclService.grantPermission(d.getId(), AclObjectType.DOCUMENT, admin.getId(), AclPrincipalType.USER, AclPermission.ADMIN);
            aclService.grantPermission(d.getId(), AclObjectType.DOCUMENT, admin.getId(), AclPrincipalType.USER, AclPermission.READ);
            aclService.grantPermission(d.getId(), AclObjectType.DOCUMENT, admin.getId(), AclPrincipalType.USER, AclPermission.WRITE);
            aclService.grantPermission(d.getId(), AclObjectType.DOCUMENT, admin.getId(), AclPrincipalType.USER, AclPermission.DELETE);
        });
        System.out.println("ACL FIXED.");
    }
}
