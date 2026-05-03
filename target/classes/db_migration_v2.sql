-- DMS v2.0 Migration Script
-- Run this if upgrading from v1.x (Hibernate ddl-auto=update will also auto-apply)

-- 1. Tenants table
CREATE TABLE IF NOT EXISTS tenants (
    id              VARCHAR(64)  PRIMARY KEY,
    name            VARCHAR(255) NOT NULL,
    bucket_prefix   VARCHAR(100) NOT NULL,
    default_locale  VARCHAR(10)  DEFAULT 'en',
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP
);

-- 2. Add tenant_id to users
ALTER TABLE users ADD COLUMN IF NOT EXISTS tenant_id       VARCHAR(64)  NOT NULL DEFAULT 'default';
ALTER TABLE users ADD COLUMN IF NOT EXISTS preferred_locale VARCHAR(10) DEFAULT 'en';
CREATE INDEX IF NOT EXISTS idx_users_tenant ON users(tenant_id);

-- 3. Add tenant_id to applications
ALTER TABLE applications ADD COLUMN IF NOT EXISTS tenant_id VARCHAR(64) NOT NULL DEFAULT 'default';
CREATE INDEX IF NOT EXISTS idx_app_tenant ON applications(tenant_id);

-- 4. Add tenant_id to file_documents
ALTER TABLE file_documents ADD COLUMN IF NOT EXISTS tenant_id VARCHAR(64) NOT NULL DEFAULT 'default';
CREATE INDEX IF NOT EXISTS idx_fd_tenant     ON file_documents(tenant_id);
CREATE INDEX IF NOT EXISTS idx_fd_tenant_app ON file_documents(tenant_id, application_name);

-- 5. Seed default tenant
INSERT INTO tenants (id, name, bucket_prefix, default_locale, is_active, created_at)
VALUES ('default', 'Default Tenant', 'default-', 'en', TRUE, NOW())
ON CONFLICT (id) DO NOTHING;
