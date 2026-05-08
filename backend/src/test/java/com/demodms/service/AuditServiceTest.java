package com.demodms.service;

import com.demodms.model.AuditLog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
@Transactional
class AuditServiceTest {

    @Autowired private AuditService auditService;

    @Test
    @DisplayName("Audit-Log schreiben und abrufen")
    void logAndRetrieve() {
        UUID userId = UUID.randomUUID();
        UUID objectId = UUID.randomUUID();
        
        auditService.log(userId, "TEST_ACTION", "TEST_OBJECT", objectId, Map.of("info", "test"), "127.0.0.1");
        
        Page<AuditLog> logs = auditService.getByUser(userId, PageRequest.of(0, 10));
        assertEquals(1, logs.getTotalElements());
        AuditLog entry = logs.getContent().get(0);
        assertEquals("TEST_ACTION", entry.getAction());
        assertEquals("test", entry.getDetails().get("info"));
    }

    @Test
    @DisplayName("Audit-Log nach Objekt abrufen")
    void logAndRetrieveByObject() {
        UUID userId = UUID.randomUUID();
        UUID objectId = UUID.randomUUID();
        
        auditService.log(userId, "CREATE", "DOCUMENT", objectId);
        
        Page<AuditLog> logs = auditService.getByObject("DOCUMENT", objectId, PageRequest.of(0, 10));
        assertEquals(1, logs.getTotalElements());
        assertEquals("CREATE", logs.getContent().get(0).getAction());
    }
}
