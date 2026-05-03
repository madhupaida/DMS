package com.dms.service.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.InputStream;
import java.time.Duration;

/**
 * AWS S3 storage implementation — active when storage.provider=s3.
 * Swap from MinIO by setting storage.provider=s3 and the four aws.* properties.
 */
@Service
@ConditionalOnProperty(name = "storage.provider", havingValue = "s3")
@Slf4j
public class AwsS3StorageService implements StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    public AwsS3StorageService(
            @Value("${aws.region:us-east-1}") String region,
            @Value("${aws.access-key-id:}") String accessKey,
            @Value("${aws.secret-access-key:}") String secretKey) {

        var credentials = (!accessKey.isBlank())
                ? StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey))
                : null; // falls back to DefaultCredentialsProvider (IAM role)

        var builder = S3Client.builder().region(Region.of(region));
        var presignerBuilder = S3Presigner.builder().region(Region.of(region));
        if (credentials != null) {
            builder.credentialsProvider(credentials);
            presignerBuilder.credentialsProvider(credentials);
        }
        this.s3Client = builder.build();
        this.s3Presigner = presignerBuilder.build();
        log.info("AWS S3 storage provider initialised (region={})", region);
    }

    @Override public String getProviderName() { return "aws-s3"; }

    @Override
    public void ensureBucketExists(String bucketName) {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(bucketName).build());
            log.info("Created S3 bucket: {}", bucketName);
        } catch (Exception e) {
            throw new RuntimeException("S3 bucket check failed: " + bucketName, e);
        }
    }

    @Override
    public void uploadFile(String bucketName, String objectKey, MultipartFile file) {
        try {
            ensureBucketExists(bucketName);
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucketName).key(objectKey)
                            .contentType(file.getContentType())
                            .contentLength(file.getSize())
                            .build(),
                    RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            log.debug("S3 upload: {}/{}", bucketName, objectKey);
        } catch (Exception e) {
            throw new RuntimeException("S3 upload failed: " + objectKey, e);
        }
    }

    @Override
    public InputStream downloadFile(String bucketName, String objectKey) {
        try {
            return s3Client.getObject(GetObjectRequest.builder()
                    .bucket(bucketName).key(objectKey).build());
        } catch (Exception e) {
            throw new RuntimeException("S3 download failed: " + objectKey, e);
        }
    }

    @Override
    public void deleteFile(String bucketName, String objectKey) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName).key(objectKey).build());
            log.debug("S3 delete: {}/{}", bucketName, objectKey);
        } catch (Exception e) {
            throw new RuntimeException("S3 delete failed: " + objectKey, e);
        }
    }

    @Override
    public String generatePresignedUrl(String bucketName, String objectKey, int expirySeconds) {
        var presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(expirySeconds))
                .getObjectRequest(GetObjectRequest.builder()
                        .bucket(bucketName).key(objectKey).build())
                .build();
        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }
}
