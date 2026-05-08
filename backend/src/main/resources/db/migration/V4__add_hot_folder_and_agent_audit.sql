CREATE TABLE hot_folders (
    id UUID PRIMARY KEY,
    path VARCHAR(500) NOT NULL,
    name VARCHAR(255) NOT NULL,
    agent_pipeline VARCHAR(100) NOT NULL,
    target_folder_id UUID REFERENCES folders(id),
    owner_user_id UUID REFERENCES users(id),
    active BOOLEAN DEFAULT true,
    rules JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE agent_audit_log (
    id UUID PRIMARY KEY,
    timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    agent_name VARCHAR(100) NOT NULL,
    action_type VARCHAR(50) NOT NULL,
    hot_folder_id UUID REFERENCES hot_folders(id),
    document_id UUID REFERENCES documents(id),
    source_path TEXT,
    target_path TEXT,
    extracted_metadata JSONB,
    status VARCHAR(20) NOT NULL,
    error_message TEXT,
    processing_duration_ms INTEGER,
    user_context UUID REFERENCES users(id)
);

CREATE INDEX idx_agent_audit_timestamp ON agent_audit_log(timestamp);
CREATE INDEX idx_agent_audit_hot_folder ON agent_audit_log(hot_folder_id);
CREATE INDEX idx_agent_audit_document ON agent_audit_log(document_id);
