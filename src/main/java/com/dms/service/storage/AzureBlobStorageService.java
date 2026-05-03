package com.dms.service.storage;

import com.azure.storage.blob.*;
import com.azure.storage.blob.models.BlobErrorCode;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.sas.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.OffsetDateTime;

/**
 * Azure Blob Storage implementation — active when storage.provider=azure.
 * Swap from MinIO by setting storage.provider=azure and azure.storage.connection-string.
 */
@Service
@ConditionalOnProperty(name = "storage.provider", havingValue = "azure")
@Slf4j
public class AzureBlobStorageService implements StorageService {

    private final BlobServiceClient blobServiceClient;

    public AzureBlobStorageService(
            @Value("${azure.storage.connection-string}") String connectionString) {
        this.blobServiceClient = new BlobServiceClientBuilder()
                .connectionString(connectionString)
                .buildClient();
        log.info("Azure Blob storage provider initialised");
    }

    @Override public String getProviderName() { return "azure-blob"; }

    @Override
    public void ensureBucketExists(String containerName) {
        try {
            blobServiceClient.createBlobContainerIfNotExists(containerName);
            log.debug("Azure container ensured: {}", containerName);
        } catch (Exception e) {
            throw new RuntimeException("Azure container creation failed: " + containerName, e);
        }
    }

    @Override
    public void uploadFile(String containerName, String objectKey, MultipartFile file) {
        try {
            ensureBucketExists(containerName);
            BlobClient blobClient = blobServiceClient
                    .getBlobContainerClient(containerName)
                    .getBlobClient(objectKey);
            blobClient.upload(file.getInputStream(), file.getSize(), true);
            log.debug("Azure upload: {}/{}", containerName, objectKey);
        } catch (Exception e) {
            throw new RuntimeException("Azure upload failed: " + objectKey, e);
        }
    }

    @Override
    public InputStream downloadFile(String containerName, String objectKey) {
        try {
            return blobServiceClient
                    .getBlobContainerClient(containerName)
                    .getBlobClient(objectKey)
                    .openInputStream();
        } catch (Exception e) {
            throw new RuntimeException("Azure download failed: " + objectKey, e);
        }
    }

    @Override
    public void deleteFile(String containerName, String objectKey) {
        try {
            blobServiceClient
                    .getBlobContainerClient(containerName)
                    .getBlobClient(objectKey)
                    .delete();
            log.debug("Azure delete: {}/{}", containerName, objectKey);
        } catch (Exception e) {
            throw new RuntimeException("Azure delete failed: " + objectKey, e);
        }
    }

    @Override
    public String generatePresignedUrl(String containerName, String objectKey, int expirySeconds) {
        BlobClient blobClient = blobServiceClient
                .getBlobContainerClient(containerName)
                .getBlobClient(objectKey);

        BlobSasPermission permission = new BlobSasPermission().setReadPermission(true);
        BlobServiceSasSignatureValues sasValues = new BlobServiceSasSignatureValues(
                OffsetDateTime.now().plusSeconds(expirySeconds), permission);

        return blobClient.getBlobUrl() + "?" + blobClient.generateSas(sasValues);
    }
}
