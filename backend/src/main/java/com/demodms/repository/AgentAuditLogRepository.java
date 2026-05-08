package com.demodms.repository;

import com.demodms.model.AgentAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface AgentAuditLogRepository extends JpaRepository<AgentAuditLog, UUID> {
    
    @Modifying
    @Query("UPDATE AgentAuditLog a SET a.documentId = null WHERE a.documentId = :documentId")
    void nullifyDocumentReferences(@Param("documentId") UUID documentId);
}
