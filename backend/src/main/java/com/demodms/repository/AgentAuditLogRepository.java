package com.demodms.repository;

import com.demodms.model.AgentAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AgentAuditLogRepository extends JpaRepository<AgentAuditLog, UUID> {
}
