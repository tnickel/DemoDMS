package com.demodms.service;

import com.demodms.model.AuditLog;
import com.demodms.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Audit-Service – Protokolliert JEDE datenverändernde Operation.
 * Einträge sind append-only (geschützt durch DB-Trigger).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Schreibt einen Audit-Log-Eintrag.
     */
    @Transactional
    public void log(UUID userId, String action, String objectType, UUID objectId,
                    Map<String, Object> details, String ipAddress) {
        AuditLog entry = AuditLog.builder()
            .userId(userId)
            .action(action)
            .objectType(objectType)
            .objectId(objectId)
            .details(details)
            .ipAddress(ipAddress)
            .build();
        auditLogRepository.save(entry);
        log.debug("Audit: user={} action={} type={} id={}", userId, action, objectType, objectId);
    }

    /**
     * Kurzform ohne IP-Adresse.
     */
    @Transactional
    public void log(UUID userId, String action, String objectType, UUID objectId) {
        log(userId, action, objectType, objectId, null, null);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getByUser(UUID userId, Pageable pageable) {
        return auditLogRepository.findByUserIdOrderByTimestampDesc(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getByObject(String objectType, UUID objectId, Pageable pageable) {
        return auditLogRepository.findByObjectTypeAndObjectIdOrderByTimestampDesc(objectType, objectId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getAll(Pageable pageable) {
        return auditLogRepository.findAllByOrderByTimestampDesc(pageable);
    }
}
