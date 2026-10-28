package com.learnhub.service;

import com.learnhub.config.AppProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Thin wrapper around MinIO (S3-compatible object storage) for videos, documents and certificates.
 */
@Service
public class StorageService {

    private static final Logger log = LoggerFactory.getLogger(StorageService.class);
    /** Multipart chunk size used when the upload size is unknown. */
    private static final long PART_SIZE = 10L * 1024 * 1024;

    private final MinioClient minio;
    private final String bucket;

    public StorageService(MinioClient minio, AppProperties properties) {
        this.minio = minio;
        this.bucket = properties.minio().bucket();
    }

    /** Set once the bucket is known to exist, so the check runs only until MinIO is reachable. */
    private volatile boolean bucketReady = false;

    /**
     * Tries to create the bucket at startup. Failure is only logged: MinIO may still be starting,
     * and the next upload retries through {@link #ensureBucket()}.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void initBucket() {
        try {
            ensureBucket();
        } catch (StorageException e) {
            log.warn("MinIO is not reachable yet, the bucket will be created on the first upload: {}",
                    e.getCause().getMessage());
        }
    }

    public void ensureBucket() {
        if (bucketReady) {
            return;
        }
        try {
            if (!minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("Created MinIO bucket '{}'", bucket);
            }
            bucketReady = true;
        } catch (Exception e) {
            throw new StorageException("Bucket '" + bucket + "' is not available", e);
        }
    }

    /**
     * Stores a stream and returns its object key, e.g. {@code videos/2026/10/3f2a...-intro.mp4}.
     *
     * @param size exact size in bytes, or -1 if unknown (multipart upload)
     */
    public String upload(String folder, String originalName, InputStream data, long size, String contentType) {
        String key = "%s/%d/%02d/%s-%s".formatted(folder, LocalDate.now().getYear(), LocalDate.now().getMonthValue(),
                UUID.randomUUID(), sanitize(originalName));
        try {
            minio.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(data, size, size < 0 ? PART_SIZE : -1)
                    .contentType(contentType)
                    .build());
            return key;
        } catch (Exception e) {
            throw new StorageException("Upload failed for " + originalName, e);
        }
    }

    public long size(String key) {
        try {
            return minio.statObject(StatObjectArgs.builder().bucket(bucket).object(key).build()).size();
        } catch (Exception e) {
            throw new StorageException("Cannot read metadata of " + key, e);
        }
    }

    /** Opens a byte range of an object (used for video seeking with HTTP Range requests). */
    public InputStream download(String key, long offset, long length) {
        try {
            return minio.getObject(GetObjectArgs.builder().bucket(bucket).object(key).offset(offset).length(length).build());
        } catch (Exception e) {
            throw new StorageException("Cannot read " + key, e);
        }
    }

    public InputStream download(String key) {
        try {
            return minio.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception e) {
            throw new StorageException("Cannot read " + key, e);
        }
    }

    public void delete(String key) {
        try {
            minio.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception e) {
            throw new StorageException("Cannot delete " + key, e);
        }
    }

    /** Keeps file names safe for object keys and HTTP headers. */
    static String sanitize(String name) {
        String cleaned = name == null ? "file" : name.replaceAll("[^A-Za-z0-9._-]", "_");
        return cleaned.length() > 100 ? cleaned.substring(cleaned.length() - 100) : cleaned;
    }

    public static class StorageException extends RuntimeException {
        public StorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
