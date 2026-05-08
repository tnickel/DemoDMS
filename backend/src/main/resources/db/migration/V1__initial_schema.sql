-- ============================================================================
-- DemoDMS – Initiales Datenbankschema
-- Stufe 1: Core mit ACL, Versionierung und GoBD-Revisionssicherheit
-- ============================================================================

-- Benutzer
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- Benutzergruppen
CREATE TABLE groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Zuordnung Benutzer <-> Gruppen
CREATE TABLE user_groups (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, group_id)
);

-- Ordnerstruktur
CREATE TABLE folders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    parent_id UUID REFERENCES folders(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (name, parent_id)
);

-- Dokumente
CREATE TABLE documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(500) NOT NULL,
    description VARCHAR(2000),
    file_path VARCHAR(1000) NOT NULL,
    mime_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    current_version INTEGER NOT NULL DEFAULT 1,
    created_by UUID NOT NULL REFERENCES users(id),
    folder_id UUID REFERENCES folders(id),
    is_revision_safe BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- Dokument-Versionen
CREATE TABLE document_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    version_number INTEGER NOT NULL,
    file_path VARCHAR(1000) NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    size_bytes BIGINT NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    change_comment VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (document_id, version_number)
);

-- ACL-Einträge
CREATE TABLE acl_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    object_id UUID NOT NULL,
    object_type VARCHAR(20) NOT NULL CHECK (object_type IN ('DOCUMENT', 'FOLDER')),
    principal_id UUID NOT NULL,
    principal_type VARCHAR(20) NOT NULL CHECK (principal_type IN ('USER', 'GROUP')),
    permission VARCHAR(20) NOT NULL CHECK (permission IN ('READ', 'WRITE', 'DELETE', 'ADMIN')),
    granted BOOLEAN NOT NULL DEFAULT true
);

CREATE INDEX idx_acl_object ON acl_entries(object_id, object_type);
CREATE INDEX idx_acl_principal ON acl_entries(principal_id, principal_type);

-- Audit-Log (append-only)
CREATE TABLE audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    user_id UUID REFERENCES users(id),
    action VARCHAR(50) NOT NULL,
    object_type VARCHAR(50),
    object_id UUID,
    details JSONB,
    ip_address VARCHAR(45)
);

CREATE INDEX idx_audit_user ON audit_log(user_id);
CREATE INDEX idx_audit_timestamp ON audit_log(timestamp);
CREATE INDEX idx_audit_object ON audit_log(object_type, object_id);

-- ============================================================================
-- GoBD-Revisionssicherheit: DB-Trigger
-- Verhindert UPDATE und DELETE auf revisionssichere Dokumente
-- ============================================================================

-- Trigger: Verhindert UPDATE auf revisionssichere Dokumente
CREATE OR REPLACE FUNCTION prevent_revision_safe_update()
RETURNS TRIGGER AS $$
BEGIN
    IF OLD.is_revision_safe = true THEN
        -- Erlaube NUR das Setzen von is_revision_safe von false auf true
        IF NEW.is_revision_safe = OLD.is_revision_safe
           AND (NEW.title != OLD.title
                OR NEW.description IS DISTINCT FROM OLD.description
                OR NEW.file_path != OLD.file_path
                OR NEW.checksum_sha256 != OLD.checksum_sha256
                OR NEW.current_version != OLD.current_version
                OR NEW.folder_id IS DISTINCT FROM OLD.folder_id) THEN
            RAISE EXCEPTION 'GoBD-Verstoß: Revisionssicheres Dokument (ID: %) darf nicht verändert werden.', OLD.id;
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_revision_safe_update
    BEFORE UPDATE ON documents
    FOR EACH ROW
    EXECUTE FUNCTION prevent_revision_safe_update();

-- Trigger: Verhindert DELETE auf revisionssichere Dokumente
CREATE OR REPLACE FUNCTION prevent_revision_safe_delete()
RETURNS TRIGGER AS $$
BEGIN
    IF OLD.is_revision_safe = true THEN
        RAISE EXCEPTION 'GoBD-Verstoß: Revisionssicheres Dokument (ID: %) darf nicht gelöscht werden.', OLD.id;
    END IF;
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_revision_safe_delete
    BEFORE DELETE ON documents
    FOR EACH ROW
    EXECUTE FUNCTION prevent_revision_safe_delete();

-- Trigger: Audit-Log darf nicht gelöscht werden
CREATE OR REPLACE FUNCTION prevent_audit_log_delete()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Compliance-Verstoß: Audit-Log-Einträge dürfen nicht gelöscht werden.';
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_audit_log_delete
    BEFORE DELETE ON audit_log
    FOR EACH ROW
    EXECUTE FUNCTION prevent_audit_log_delete();

-- Trigger: Audit-Log darf nicht verändert werden
CREATE TRIGGER trg_prevent_audit_log_update
    BEFORE UPDATE ON audit_log
    FOR EACH ROW
    EXECUTE FUNCTION prevent_audit_log_delete();
