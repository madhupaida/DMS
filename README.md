# DMS Backend v2.0 — Document Management System

## What's New in v2.0

| Feature | Detail |
|---|---|
| **A. MCP Connectors** | `McpPostgresConfig` + `McpStorageConfig` — named health indicators discoverable by MCP server bridges |
| **B. Pluggable Storage** | `StorageService` interface with three implementations: MinIO, AWS S3, Azure Blob |
| **C. NFR Coverage** | Rate limiting, caching, structured logging, actuator metrics, presigned URL expiry, BCrypt, CORS |
| **D. Multi-Tenant** | `TenantFilter` → `TenantContext` → scoped DB queries + tenant-prefixed buckets |
| **E. Multilingual** | 5 locales (en, hi, de, fr, ja) — locale resolved per-request from header/tenant/user preference |

## Quick Start

```bash
# MinIO (default)
STORAGE_PROVIDER=minio MINIO_ENDPOINT=http://localhost:9000 ./mvnw spring-boot:run

# AWS S3
STORAGE_PROVIDER=s3 AWS_REGION=us-east-1 AWS_ACCESS_KEY_ID=... AWS_SECRET_ACCESS_KEY=... ./mvnw spring-boot:run

# Azure Blob
STORAGE_PROVIDER=azure AZURE_STORAGE_CONNECTION_STRING="DefaultEndpointsProtocol=https;..." ./mvnw spring-boot:run
```

## Multi-Tenant Usage

Send `X-Tenant-ID` header on every request:

```
X-Tenant-ID: acme
Authorization: Bearer <token>
```

Or use subdomain routing: `https://acme.your-dms.com/api/...`

## Multilingual Usage

Send `Accept-Language` or `X-Locale` header:

```
Accept-Language: de
# or
X-Locale: hi
```

Supported: `en`, `hi`, `de`, `fr`, `ja`

## MCP Endpoints

```
GET /actuator/health           → composite (DB + storage)
GET /actuator/health/mcpPostgresHealth
GET /actuator/health/mcpStorageHealth
GET /actuator/metrics
GET /actuator/prometheus
```

## Storage Provider Config

| Provider | Env Vars Required |
|---|---|
| `minio` | `MINIO_ENDPOINT`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY` |
| `s3` | `AWS_REGION`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` (or IAM role) |
| `azure` | `AZURE_STORAGE_CONNECTION_STRING` |

See `NFR.md` for the complete non-functional requirements specification.
