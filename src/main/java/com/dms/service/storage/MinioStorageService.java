package com.dms.service.storage;

import io.minio.*;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * MinIO storage implementation — active when storage.provider=minio (default).
 * Also works against any S3-compatible endpoint (Ceph, Wasabi, etc.).
 */
@Service
@ConditionalOnProperty(name = "storage.provider", havingValue = "minio", matchIfMissing = true)
@Slf4j
public class MinioStorageService implements StorageService {

    private final MinioClient minioClient;

    @Value("${minio.presigned-url-expiry:3600}")
    private int defaultExpiry;

    public MinioStorageService(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    @Override public String getProviderName() { return "minio"; }

    @Override
    public void ensureBucketExists(String bucketName) {
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                log.info("Created MinIO bucket: {}", bucketName);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to ensure bucket: " + bucketName, e);
        }
    }

    @Override
    public void uploadFile(String bucketName, String objectKey, MultipartFile file) {
        try {
            ensureBucketExists(bucketName);
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName).object(objectKey)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
            log.debug("MinIO upload: {}/{}", bucketName, objectKey);
        } catch (Exception e) {
            throw new RuntimeException("MinIO upload failed: " + objectKey, e);
        }
    }

    @Override
    public InputStream downloadFile(String bucketName, String objectKey) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(bucketName).object(objectKey).build());
        } catch (Exception e) {
            throw new RuntimeException("MinIO download failed: " + objectKey, e);
        }
    }

    @Override
    public void deleteFile(String bucketName, String objectKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucketName).object(objectKey).build());
            log.debug("MinIO delete: {}/{}", bucketName, objectKey);
        } catch (Exception e) {
            throw new RuntimeException("MinIO delete failed: " + objectKey, e);
        }
    }

    @Override
    public String generatePresignedUrl(String bucketName, String objectKey, int expirySeconds) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET).bucket(bucketName).object(objectKey)
                    .expiry(expirySeconds, TimeUnit.SECONDS).build());
        } catch (Exception e) {
            throw new RuntimeException("MinIO presigned URL failed: " + objectKey, e);
        }
    }
}
