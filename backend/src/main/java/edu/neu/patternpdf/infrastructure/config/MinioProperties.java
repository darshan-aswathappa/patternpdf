package edu.neu.patternpdf.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code patternpdf.storage.minio.*}: where the MinIO (S3-compatible) server is and which bucket to use. Only
 * read when {@code patternpdf.storage.type=minio}; credentials come from environment variables.
 */
@ConfigurationProperties(prefix = "patternpdf.storage.minio")
public record MinioProperties(String endpoint, String accessKey, String secretKey, String bucket) {

    /** Fails fast with a readable message instead of an SDK error on the first upload. */
    public void requireComplete() {
        if (isBlank(endpoint) || isBlank(accessKey) || isBlank(secretKey) || isBlank(bucket)) {
            throw new IllegalStateException("patternpdf.storage.type=minio needs endpoint, bucket, and the "
                    + "MINIO_ACCESS_KEY / MINIO_SECRET_KEY environment variables");
        }
    }

    @Override
    public String toString() {
        return "MinioProperties[endpoint=" + endpoint + ", bucket=" + bucket + "]";
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
