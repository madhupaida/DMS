package com.dms.service;

import com.dms.dto.*;
import com.dms.entity.FileDocument;
import com.dms.i18n.MessageService;
import com.dms.repository.FileDocumentRepository;
import com.dms.service.storage.StorageService;
import com.dms.tenant.TenantContext;
import com.dms.tenant.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * File service — storage-provider-agnostic, tenant-scoped, i18n-aware.
 *
 * Multi-Tenant: All file operations are scoped to the current tenant.
 *   Bucket names are prefixed: "{tenantPrefix}-{bucketName}".
 *   Queries are filtered by tenantId column.
 *
 * Storage abstraction: Depends on StorageService interface, not MinIO directly.
 *   Swap MinIO → S3 → Azure by changing storage.provider in application.yml.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FileService {

    private final FileDocumentRepository fileRepo;
    private final StorageService storageService;   // ← interface, not MinioService
    private final TenantService tenantService;
    private final MessageService messageService;

    @Value("${minio.presigned-url-expiry:3600}")
    private int presignedUrlExpiry;

    // ── Upload ─────────────────────────────────────────────────────────────────

    public FileResponse uploadSingle(MultipartFile file, String applicationName,
                                     String bucketName, String fileCategory,
                                     String folderPath, boolean replaceFile,
                                     String tag, String entityType, String uploadedBy) {
        return toResponse(doUpload(file, applicationName, bucketName, fileCategory,
                folderPath, tag, entityType, uploadedBy));
    }

    public List<FileResponse> uploadBulk(MultipartFile[] files, String applicationName,
                                          String bucketName, String fileCategory,
                                          String folderPath, boolean replaceFile,
                                          String tag, String entityType, String uploadedBy) {
        List<FileResponse> results = new ArrayList<>();
        for (MultipartFile file : files) {
            results.add(toResponse(doUpload(file, applicationName, bucketName, fileCategory,
                    folderPath, tag, entityType, uploadedBy)));
        }
        return results;
    }

    private FileDocument doUpload(MultipartFile file, String applicationName, String bucketName,
                                   String fileCategory, String folderPath,
                                   String tag, String entityType, String uploadedBy) {
        String tenantId = TenantContext.getTenant();

        // Sanitize filename
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) originalName = "unnamed_file";
        originalName = originalName.replaceAll(".*[/\\\\]", "");

        String extension  = getExtension(originalName);
        String uuid       = UUID.randomUUID().toString();
        String storedName = uuid + (extension.isEmpty() ? "" : "." + extension);
        String objectKey  = buildObjectKey(folderPath, storedName);

        // Resolve tenant-scoped bucket name
        String tenantBucket = tenantService.tenantBucket(bucketName);

        // DB first, storage second (atomic rollback pattern)
        FileDocument doc = FileDocument.builder()
                .uuid(uuid)
                .tenantId(tenantId)
                .originalName(originalName)
                .storedName(storedName)
                .fileExtension(extension)
                .fileSize(file.getSize())
                .fileSizeFormatted(formatSize(file.getSize()))
                .contentType(file.getContentType())
                .bucketName(tenantBucket)
                .folderPath(folderPath != null && !folderPath.isBlank() ? folderPath : null)
                .objectKey(objectKey)
                .applicationName(applicationName)
                .category(fileCategory != null && !fileCategory.isBlank() ? fileCategory : null)
                .tag(tag != null && !tag.isBlank() ? tag : null)
                .entityType(entityType != null && !entityType.isBlank() ? entityType : null)
                .uploadedBy(uploadedBy)
                .build();

        doc = fileRepo.save(doc);
        log.debug("DB record saved [tenant={}] {} (uuid={})", tenantId, originalName, uuid);

        try {
            storageService.uploadFile(tenantBucket, objectKey, file);
            log.debug("[{}] Storage upload complete: {}", storageService.getProviderName(), objectKey);
        } catch (Exception e) {
            log.error("Storage upload failed for {}. Rolling back DB record.", objectKey, e);
            fileRepo.delete(doc);
            throw new RuntimeException(messageService.get("error.upload.failed", e.getMessage()), e);
        }
        return doc;
    }

    // ── Download ───────────────────────────────────────────────────────────────

    public InputStream downloadByUuid(String uuid) {
        FileDocument doc = getDocByUuid(uuid);
        return storageService.downloadFile(doc.getBucketName(), doc.getObjectKey());
    }

    public List<InputStream> downloadBulk(List<String> uuids) {
        List<InputStream> streams = new ArrayList<>();
        for (String uuid : uuids) streams.add(downloadByUuid(uuid));
        return streams;
    }

    // ── Query (all scoped by tenantId) ─────────────────────────────────────────

    public Page<FileResponse> listByApplication(String applicationName, int page, int size, String keyword) {
        String tenantId = TenantContext.getTenant();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<FileDocument> docs = (keyword != null && !keyword.isBlank())
                ? fileRepo.findByTenantIdAndApplicationNameAndKeyword(tenantId, applicationName, keyword, pageable)
                : fileRepo.findByTenantIdAndApplicationNameAndDeletedFalse(tenantId, applicationName, pageable);
        return docs.map(this::toResponse);
    }

    public Page<FileResponse> listByFolder(String applicationName, String folderPath, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return fileRepo.findByTenantIdAndApplicationNameAndFolderPathAndDeletedFalse(
                TenantContext.getTenant(), applicationName, folderPath, pageable).map(this::toResponse);
    }

    public Page<FileResponse> listByBucket(String bucketName, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return fileRepo.findByTenantIdAndBucketNameAndDeletedFalse(
                TenantContext.getTenant(), bucketName, pageable).map(this::toResponse);
    }

    public Page<FileResponse> getRecent(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return fileRepo.findByTenantIdAndDeletedFalse(TenantContext.getTenant(), pageable).map(this::toResponse);
    }

    public List<FileResponse> getPinned() {
        return fileRepo.findByTenantIdAndPinnedTrueAndDeletedFalse(TenantContext.getTenant())
                .stream().map(this::toResponse).toList();
    }

    public Page<FileResponse> getDeleted(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("deletedAt").descending());
        return fileRepo.findByTenantIdAndDeletedTrue(TenantContext.getTenant(), pageable).map(this::toResponse);
    }

    public Page<FileResponse> getStarred(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return fileRepo.findByTenantIdAndStarredTrueAndDeletedFalse(TenantContext.getTenant(), pageable).map(this::toResponse);
    }

    public DashboardStats getDashboardStats() {
        String tenantId = TenantContext.getTenant();
        return DashboardStats.builder()
                .totalFiles(fileRepo.countByTenantIdAndDeletedFalse(tenantId))
                .pdfCount(fileRepo.countPdfByTenant(tenantId))
                .docCount(fileRepo.countDocByTenant(tenantId))
                .excelCount(fileRepo.countExcelByTenant(tenantId))
                .build();
    }

    public FileResponse getByUuid(String uuid) { return toResponse(getDocByUuid(uuid)); }

    // ── File actions ───────────────────────────────────────────────────────────

    public void softDelete(String uuid) {
        FileDocument doc = getDocByUuid(uuid);
        doc.setDeleted(true);
        doc.setDeletedAt(LocalDateTime.now());
        fileRepo.save(doc);
    }

    public void bulkDelete(List<String> uuids) { uuids.forEach(this::softDelete); }

    public FileResponse restore(String uuid) {
        FileDocument doc = getDocByUuid(uuid);
        doc.setDeleted(false);
        doc.setDeletedAt(null);
        return toResponse(fileRepo.save(doc));
    }

    public FileResponse togglePin(String uuid) {
        FileDocument doc = getDocByUuid(uuid);
        doc.setPinned(!doc.isPinned());
        return toResponse(fileRepo.save(doc));
    }

    public FileResponse toggleStar(String uuid) {
        FileDocument doc = getDocByUuid(uuid);
        doc.setStarred(!doc.isStarred());
        return toResponse(fileRepo.save(doc));
    }

    public PresignedUrlResponse getPresignedUrl(String uuid) {
        FileDocument doc = getDocByUuid(uuid);
        String url = storageService.generatePresignedUrl(doc.getBucketName(), doc.getObjectKey(), presignedUrlExpiry);
        return PresignedUrlResponse.builder().uuid(uuid).url(url).build();
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private FileDocument getDocByUuid(String uuid) {
        return fileRepo.findByUuidAndTenantId(uuid, TenantContext.getTenant())
                .orElseThrow(() -> new RuntimeException(messageService.get("error.file.notfound", uuid)));
    }

    private FileResponse toResponse(FileDocument doc) {
        return FileResponse.builder()
                .uuid(doc.getUuid())
                .tenantId(doc.getTenantId())
                .originalName(doc.getOriginalName())
                .fileExtension(doc.getFileExtension())
                .fileSize(doc.getFileSize())
                .fileSizeFormatted(doc.getFileSizeFormatted())
                .contentType(doc.getContentType())
                .bucketName(doc.getBucketName())
                .folderPath(doc.getFolderPath())
                .applicationName(doc.getApplicationName())
                .category(doc.getCategory())
                .tag(doc.getTag())
                .entityType(doc.getEntityType())
                .uploadedBy(doc.getUploadedBy())
                .deleted(doc.isDeleted())
                .starred(doc.isStarred())
                .pinned(doc.isPinned())
                .createdAt(doc.getCreatedAt())
                .updatedAt(doc.getUpdatedAt())
                .build();
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    private String buildObjectKey(String folderPath, String storedName) {
        if (folderPath == null || folderPath.isBlank()) return storedName;
        String path = folderPath.startsWith("/") ? folderPath.substring(1) : folderPath;
        return path.endsWith("/") ? path + storedName : path + "/" + storedName;
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.2f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format("%.2f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }
}
