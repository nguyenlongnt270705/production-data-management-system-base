package com.example.demo.service;

import com.example.demo.config.MinioProperties;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Toàn bộ thao tác MinIO (bucket, upload, delete, public URL).
 * UserService chỉ gọi các method public ở đây — không nhúng SDK MinIO.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinioService {

    public static final long MAX_AVATAR_SIZE = 5L * 1024 * 1024;

    private static final int BOOTSTRAP_MAX_ATTEMPTS = 3;
    private static final long BOOTSTRAP_RETRY_DELAY_MS = 400L;

    private static final Map<String, String> IMAGE_CONTENT_TYPE_TO_EXT = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private static final String PUBLIC_READ_POLICY = """
            {
              "Version": "2012-10-17",
              "Statement": [
                {
                  "Effect": "Allow",
                  "Principal": {"AWS": ["*"]},
                  "Action": ["s3:GetObject"],
                  "Resource": [
                    "arn:aws:s3:::%1$s/avatars/*"
                  ]
                }
              ]
            }
            """;

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;

    private volatile boolean bucketReady;

    public record UploadedObject(String objectKey, String publicUrl, long size) {
    }

    @PostConstruct
    void bootstrapBucket() {
        try {
            ensureBucketReady();
        } catch (Exception e) {
            log.warn("MinIO bootstrap deferred (will retry on first upload): {}", e.getMessage());
        }
    }

    /** Upload avatar user → key {@code avatars/users/{userId}/{uuid}.ext}. */
    public UploadedObject uploadUserAvatar(Long userId, MultipartFile file) {
        if (userId == null) {
            throw AppException.error(ErrorMessage.BAD_REQUEST, "Thiếu userId khi upload avatar");
        }
        String contentType = validateImage(file);
        ensureBucketReady();

        String extension = IMAGE_CONTENT_TYPE_TO_EXT.get(contentType);
        String objectKey = "avatars/users/" + userId + "/" + UUID.randomUUID() + extension;

        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .object(objectKey)
                    .stream(inputStream, file.getSize(), -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            log.error("MinIO avatar upload failed (key={}, endpoint={}, bucket={}): {}",
                    objectKey, minioProperties.getEndpoint(), minioProperties.getBucket(), e.getMessage(), e);
            throw AppException.error(ErrorMessage.STORAGE_ERROR, "MinIO: " + e.getMessage());
        }

        String publicUrl = buildPublicUrl(objectKey);
        log.info("MinIO avatar uploaded: {} ({} bytes, type={})", objectKey, file.getSize(), contentType);
        return new UploadedObject(objectKey, publicUrl, file.getSize());
    }

    /** Best-effort: lỗi chỉ log, không rollback nghiệp vụ chính. */
    public void deleteByObjectKey(String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            return;
        }
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .object(objectKey)
                    .build());
            log.info("MinIO deleted: {}", objectKey);
        } catch (Exception e) {
            log.warn("MinIO delete failed (key={}): {}", objectKey, e.getMessage());
        }
    }

    public String buildPublicUrl(String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            return null;
        }
        return resolvePublicBase() + "/" + minioProperties.getBucket() + "/" + objectKey;
    }

    private synchronized void ensureBucketReady() {
        if (bucketReady) {
            return;
        }

        String bucket = minioProperties.getBucket();
        Exception lastException = null;
        for (int attempt = 1; attempt <= BOOTSTRAP_MAX_ATTEMPTS; attempt++) {
            try {
                boolean exists = minioClient.bucketExists(BucketExistsArgs.builder()
                        .bucket(bucket)
                        .build());

                if (!exists) {
                    try {
                        minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                        log.info("MinIO: created bucket '{}'", bucket);
                    } catch (Exception makeEx) {
                        log.warn("MinIO: makeBucket failed (likely race — bucket already exists): {}",
                                makeEx.getMessage());
                    }
                }

                applyPublicReadPolicy(bucket);
                bucketReady = true;
                return;
            } catch (Exception ex) {
                lastException = ex;
                if (attempt < BOOTSTRAP_MAX_ATTEMPTS) {
                    log.warn("MinIO bootstrap attempt {}/{} failed (endpoint={}, bucket={}): {}",
                            attempt, BOOTSTRAP_MAX_ATTEMPTS, minioProperties.getEndpoint(), bucket, ex.getMessage());
                    sleepBeforeRetry();
                }
            }
        }

        String errorMessage = lastException != null ? lastException.getMessage() : "unknown";
        log.error("MinIO bootstrap failed after {} attempts (endpoint={}, bucket={}): {}",
                BOOTSTRAP_MAX_ATTEMPTS, minioProperties.getEndpoint(), bucket, errorMessage, lastException);
        throw AppException.error(ErrorMessage.STORAGE_ERROR,
                "Không khởi tạo được MinIO (" + minioProperties.getEndpoint() + "): " + errorMessage);
    }

    private void sleepBeforeRetry() {
        try {
            Thread.sleep(BOOTSTRAP_RETRY_DELAY_MS);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        }
    }

    private void applyPublicReadPolicy(String bucket) {
        try {
            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                    .bucket(bucket)
                    .config(String.format(PUBLIC_READ_POLICY, bucket))
                    .build());
            log.info("MinIO: applied public-read policy on '{}/avatars/*'", bucket);
        } catch (Exception e) {
            log.warn("MinIO: setBucketPolicy failed — apply policy manually if public read needed: {}",
                    e.getMessage());
        }
    }

    private String validateImage(MultipartFile file) {
        return validateImageFile(file, MAX_AVATAR_SIZE, ErrorMessage.AVATAR_INVALID, "Ảnh đại diện tối đa 5 MB");
    }

    private String validateImageFile(MultipartFile file, long maxSize, ErrorMessage invalidError, String sizeMessage) {
        if (file == null || file.isEmpty()) {
            throw AppException.error(invalidError);
        }
        if (file.getSize() > maxSize) {
            throw AppException.error(invalidError, sizeMessage);
        }

        String claimed = file.getContentType();
        String normalized = claimed == null ? "" : claimed.toLowerCase(Locale.ROOT);
        if (!IMAGE_CONTENT_TYPE_TO_EXT.containsKey(normalized)) {
            throw AppException.error(invalidError, "Chỉ chấp nhận ảnh JPG/PNG/WebP");
        }
        return normalized;
    }

    private String resolvePublicBase() {
        String base = StringUtils.hasText(minioProperties.getPublicUrl())
                ? minioProperties.getPublicUrl().trim()
                : minioProperties.getEndpoint().trim();
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }
}
