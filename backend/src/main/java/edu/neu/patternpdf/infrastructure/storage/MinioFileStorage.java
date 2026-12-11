package edu.neu.patternpdf.infrastructure.storage;

import edu.neu.patternpdf.infrastructure.config.MinioProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Pattern: Adapter - Role: Adapter (adaptee: the MinIO Java SDK)
 * Why: Translates our four-method {@link FileStorage} into MinIO / S3 object
 * calls and turns the SDK's many
 * checked exceptions into {@link StorageException} (which the retry decorator
 * treats as transient). Switching
 * from local disk to MinIO is only {@code patternpdf.storage.type=minio}; no
 * other class changes.
 */
@Component
@ConditionalOnProperty(name = "patternpdf.storage.type", havingValue = "minio")
public class MinioFileStorage implements FileStorage {

    private static final Pattern KEY_FORMAT = Pattern
            .compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Set<String> MISSING = Set.of("NoSuchKey", "NoSuchObject");
    private static final String CONTENT_TYPE = "application/octet-stream";
    /** Let the SDK pick the multipart part size. */
    private static final long AUTO_PART_SIZE = -1;

    private final MinioClient client;
    private final String bucket;

    @Autowired
    public MinioFileStorage(MinioProperties properties) {
        this(clientFor(properties), properties.bucket());
    }

    MinioFileStorage(MinioClient client, String bucket) {
        this.client = client;
        this.bucket = bucket;
        ensureBucket();
    }

    private static MinioClient clientFor(MinioProperties properties) {
        properties.requireComplete();
        return MinioClient.builder()
                .endpoint(properties.endpoint())
                .credentials(properties.accessKey(), properties.secretKey())
                .build();
    }

    @Override
    public String put(byte[] content) {
        String key = UUID.randomUUID().toString();
        try {
            client.putObject(PutObjectArgs.builder().bucket(bucket).object(key)
                    .stream(new ByteArrayInputStream(content), content.length, AUTO_PART_SIZE)
                    .contentType(CONTENT_TYPE).build());
            return key;
        } catch (MinioException | IOException | GeneralSecurityException e) {
            throw new StorageException("Failed to store file in MinIO", e);
        }
    }

    @Override
    public byte[] read(String key) {
        try (GetObjectResponse object = client.getObject(GetObjectArgs.builder().bucket(bucket)
                .object(checked(key)).build())) {
            return object.readAllBytes();
        } catch (ErrorResponseException e) {
            if (isMissing(e)) {
                throw new StorageException("Stored file not found: " + key, e);
            }
            throw new StorageException("Failed to read stored file " + key, e);
        } catch (MinioException | IOException | GeneralSecurityException e) {
            throw new StorageException("Failed to read stored file " + key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(checked(key)).build());
        } catch (MinioException | IOException | GeneralSecurityException e) {
            throw new StorageException("Failed to delete stored file " + key, e);
        }
    }

    @Override
    public boolean exists(String key) {
        try {
            client.statObject(StatObjectArgs.builder().bucket(bucket).object(checked(key)).build());
            return true;
        } catch (ErrorResponseException e) {
            if (isMissing(e)) {
                return false;
            }
            throw new StorageException("Failed to check stored file " + key, e);
        } catch (MinioException | IOException | GeneralSecurityException e) {
            throw new StorageException("Failed to check stored file " + key, e);
        }
    }

    private void ensureBucket() {
        try {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (MinioException | IOException | GeneralSecurityException e) {
            throw new StorageException("Cannot reach MinIO bucket " + bucket, e);
        }
    }

    /**
     * Keys are generated here; anything else (e.g. a path) is refused before it
     * reaches the server.
     */
    private static String checked(String key) {
        if (key == null || !KEY_FORMAT.matcher(key).matches()) {
            throw new StorageException("Invalid storage key");
        }
        return key;
    }

    private static boolean isMissing(ErrorResponseException e) {
        return e.errorResponse() != null && MISSING.contains(e.errorResponse().code());
    }
}
