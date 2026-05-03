package com.dms.repository;

import com.dms.entity.FileDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * All queries are tenant-scoped via tenantId column.
 * No cross-tenant data leakage is possible through this repository.
 */
public interface FileDocumentRepository extends JpaRepository<FileDocument, Long> {

    // Multi-Tenant primary lookup
    Optional<FileDocument> findByUuidAndTenantId(String uuid, String tenantId);

    // List by application
    Page<FileDocument> findByTenantIdAndApplicationNameAndDeletedFalse(
            String tenantId, String applicationName, Pageable pageable);

    @Query("SELECT f FROM FileDocument f WHERE f.tenantId = :tenantId AND f.applicationName = :appName " +
           "AND f.deleted = false AND (:keyword IS NULL OR LOWER(f.originalName) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<FileDocument> findByTenantIdAndApplicationNameAndKeyword(
            @Param("tenantId") String tenantId, @Param("appName") String appName,
            @Param("keyword") String keyword, Pageable pageable);

    Page<FileDocument> findByTenantIdAndApplicationNameAndFolderPathAndDeletedFalse(
            String tenantId, String applicationName, String folderPath, Pageable pageable);

    Page<FileDocument> findByTenantIdAndBucketNameAndDeletedFalse(
            String tenantId, String bucketName, Pageable pageable);

    Page<FileDocument> findByTenantIdAndDeletedTrue(String tenantId, Pageable pageable);

    Page<FileDocument> findByTenantIdAndStarredTrueAndDeletedFalse(String tenantId, Pageable pageable);

    List<FileDocument> findByTenantIdAndPinnedTrueAndDeletedFalse(String tenantId);

    Page<FileDocument> findByTenantIdAndDeletedFalse(String tenantId, Pageable pageable);

    // Dashboard stats (tenant-scoped)
    long countByTenantIdAndDeletedFalse(String tenantId);

    @Query("SELECT COUNT(f) FROM FileDocument f WHERE f.tenantId = :t AND f.deleted = false AND LOWER(f.fileExtension) = 'pdf'")
    long countPdfByTenant(@Param("t") String tenantId);

    @Query("SELECT COUNT(f) FROM FileDocument f WHERE f.tenantId = :t AND f.deleted = false AND LOWER(f.fileExtension) IN ('doc','docx')")
    long countDocByTenant(@Param("t") String tenantId);

    @Query("SELECT COUNT(f) FROM FileDocument f WHERE f.tenantId = :t AND f.deleted = false AND LOWER(f.fileExtension) IN ('xls','xlsx')")
    long countExcelByTenant(@Param("t") String tenantId);

    // App stats
    long countByTenantIdAndApplicationNameAndDeletedFalse(String tenantId, String applicationName);

    @Query("SELECT COUNT(f) FROM FileDocument f WHERE f.tenantId = :t AND f.applicationName = :name AND f.deleted = false AND LOWER(f.fileExtension) = 'pdf'")
    long countPdfByTenantAndApp(@Param("t") String t, @Param("name") String name);

    @Query("SELECT COUNT(f) FROM FileDocument f WHERE f.tenantId = :t AND f.applicationName = :name AND f.deleted = false AND LOWER(f.fileExtension) IN ('doc','docx')")
    long countDocByTenantAndApp(@Param("t") String t, @Param("name") String name);

    @Query("SELECT COUNT(f) FROM FileDocument f WHERE f.tenantId = :t AND f.applicationName = :name AND f.deleted = false AND LOWER(f.fileExtension) IN ('xls','xlsx')")
    long countExcelByTenantAndApp(@Param("t") String t, @Param("name") String name);
}
