package com.demodms.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "agent_audit_log")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class AgentAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant timestamp;

    @Column(name = "agent_name", nullable = false, length = 100)
    private String agentName;

    @Column(name = "action_type", nullable = false, length = 50)
    private String actionType;

    @Column(name = "hot_folder_id")
    private UUID hotFolderId;

    @Column(name = "document_id")
    private UUID documentId;

    @Column(name = "source_path", columnDefinition = "TEXT")
    private String sourcePath;

    @Column(name = "target_path", columnDefinition = "TEXT")
    private String targetPath;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extracted_metadata", columnDefinition = "jsonb")
    private Map<String, Object> extractedMetadata;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "processing_duration_ms")
    private Integer processingDurationMs;

    @Column(name = "user_context")
    private UUID userContext;
}
