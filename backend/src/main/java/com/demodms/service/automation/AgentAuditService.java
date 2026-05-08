package com.demodms.service.automation;

import com.demodms.model.AgentAuditLog;
import com.demodms.repository.AgentAuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AgentAuditService {

    private final AgentAuditLogRepository agentAuditLogRepository;

    /**
     * Loggt eine Aktion eines Agenten.
     * Propagation.REQUIRES_NEW stellt sicher, dass das Audit auch dann geschrieben wird,
     * wenn die äußere Transaktion (z.B. der Agenten-Prozess) fehlschlägt.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAction(String agentName, String actionType, UUID hotFolderId, UUID documentId, 
                          String sourcePath, String targetPath, Map<String, Object> extractedMetadata, 
                          String status, String errorMessage, Integer processingDurationMs, UUID userContext) {
        
        AgentAuditLog auditLog = AgentAuditLog.builder()
                .agentName(agentName)
                .actionType(actionType)
                .hotFolderId(hotFolderId)
                .documentId(documentId)
                .sourcePath(sourcePath)
                .targetPath(targetPath)
                .extractedMetadata(extractedMetadata)
                .status(status)
                .errorMessage(errorMessage)
                .processingDurationMs(processingDurationMs)
                .userContext(userContext)
                .build();
                
        agentAuditLogRepository.save(auditLog);
        log.debug("Agent Audit geschrieben: {} - {} - Status: {}", agentName, actionType, status);
    }
}
