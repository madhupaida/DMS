# Non-Functional Requirements (NFR) — DMS Backend v2.0

## 1. Performance
- **Target**: p95 API response < 200 ms for metadata queries; < 2 s for file upload (100 MB).
- **Implementation**:
  - PostgreSQL connection pool (HikariCP, max 20 connections, configurable via `DB_POOL_SIZE`).
  - Caffeine in-process cache for tenant lookups and application metadata (`tenants`, `applications` caches, 10-min TTL).
  - JPA batch insert/update enabled (`hibernate.jdbc.batch_size=50`).
  - All list queries use indexed columns: `tenant_id`, `application_name`, `folder_path`, `is_deleted`, `is_starred`.
  - `DB_FIRST` upload pattern: DB record saved synchronously; storage upload is the only I/O on the critical path.

## 2. Scalability
- **Stateless API**: No server-side session; JWT-based auth enables horizontal scaling behind a load balancer.
- **Object Storage**: MinIO / S3 / Azure Blob scale independently of the database.
- **Connection pool**: Configurable pool size allows vertical scaling within a single node.
- **Multi-Tenant isolation**: Tenant-scoped bucket prefixes allow per-tenant storage partitioning.

## 3. Availability & Resilience
- **Rate Limiting** (Resilience4j):
  - Upload: 10 requests / 60 s per user — protects storage from flooding.
  - Download: 50 requests / 60 s per user.
  - Returns HTTP 429 with i18n-aware error message.
- **DB-First Upload**: If object storage fails, the DB record is rolled back atomically — no orphaned metadata.
- **Health Endpoints** (Spring Actuator + MCP connectors):
  - `GET /actuator/health` — composite health: DB, storage, application.
  - `mcpPostgresHealth` — dedicated MCP PostgreSQL probe.
  - `mcpStorageHealth` — dedicated MCP storage provider probe.

## 4. Security
- BCrypt (cost-12) password hashing — brute-force resistant.
- HS256 JWT access tokens (24 h) + UUID refresh tokens (7 days, stored in DB).
- Role-Based Access Control via `@PreAuthorize`: USER, ADMIN, SUPER_ADMIN.
- CORS allowlist configurable via `CORS_ORIGINS` env var.
- File size limit: 100 MB per file, 500 MB per request (configurable).
- Presigned URLs expire in 60 minutes — no permanent public object URLs.
- Tenant isolation: all DB queries filtered by `tenant_id`; bucket names prefixed per-tenant.
- Global exception handler prevents stack traces from leaking to clients.

## 5. Maintainability
- **Storage abstraction** (`StorageService` interface): Swap MinIO → AWS S3 → Azure Blob by changing `STORAGE_PROVIDER` env var. No code changes required.
- **MCP connectors**: PostgreSQL and storage health are exposed as named Spring beans discoverable by MCP clients.
- **Zero hardcoded secrets**: All credentials, URLs, and keys via environment variables / application.yml property placeholders.
- **i18n**: All error and success messages externalised to `i18n/messages_*.properties` — add a new language without touching Java code.

## 6. Observability
- **Structured logging**: MDC includes `tenantId` on every log line.
- **Actuator metrics**: Prometheus-compatible metrics at `/actuator/prometheus`.
- **MCP health indicators**: `mcpPostgresHealth`, `mcpStorageHealth` aggregated into `/actuator/health`.

## 7. Multi-Tenancy
- **Tenant resolution**: `TenantFilter` extracts tenant from `X-Tenant-ID` header → query param → subdomain → "default".
- **Data isolation**: Every entity (`User`, `Application`, `FileDocument`) carries a `tenant_id` column. All repository queries filter by tenant.
- **Storage isolation**: Bucket names are prefixed with the tenant's `bucket_prefix` (e.g., `acme-` → `acme-hr`, `acme-finance`).
- **Cross-tenant leak prevention**: UUID lookup in `FileDocumentRepository` uses both `uuid` AND `tenant_id` — a file UUID from tenant A cannot be accessed by tenant B.

## 8. Internationalisation (i18n)
- **Locale resolution**: `Accept-Language` header → `X-Locale` header → tenant default locale → `en`.
- **Supported locales**: English (en), Hindi (hi), German (de), French (fr), Japanese (ja).
- **Message bundles**: `src/main/resources/i18n/messages_*.properties`.
- **User preference**: `User.preferredLocale` persisted per user; returned in auth responses.
- **Tenant default**: `Tenant.defaultLocale` sets the fallback for all users in that tenant.

## 9. Portability
- **Container-ready**: All config via env vars; no mounted config files required.
- **Cloud-agnostic storage**: MinIO (on-premise), AWS S3, Azure Blob Storage — single property to switch.
- **Java 17 LTS**: Long-term support; compatible with all major cloud runtimes.
