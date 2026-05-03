package com.dms.service.storage;

import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;

/**
 * Provider-agnostic object storage contract.
 * Swap implementations via storage.provider=minio|s3|azure in application.yml.
 */
public interface StorageService {

    /** Human-readable provider name (used by MCP health indicator). */
    String getProviderName();

    /** Ensure the bucket/container exists; create if absent. */
    void ensureBucketExists(String bucketName);

    /** Upload a file. Object key includes virtual folder prefix. */
    void uploadFile(String bucketName, String objectKey, MultipartFile file);

    /** Download a file as a raw InputStream. Caller must close it. */
    InputStream downloadFile(String bucketName, String objectKey);

    /** Hard-delete an object (called only on recycle-bin purge). */
    void deleteFile(String bucketName, String objectKey);

    /**
     * Generate a time-limited pre-signed / SAS URL for direct download.
     * @param expirySeconds seconds until the URL expires
     */
    String generatePresignedUrl(String bucketName, String objectKey, int expirySeconds);
}
