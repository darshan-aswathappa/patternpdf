package edu.neu.patternpdf.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.infrastructure.config.MinioProperties;
import edu.neu.patternpdf.support.MinioTestContainer;
import io.minio.BucketExistsArgs;
import io.minio.MinioClient;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** The MinIO adapter against a real MinIO server. */
@Testcontainers
class MinioFileStorageTest {

    @Container
    static final MinioTestContainer MINIO = new MinioTestContainer();

    private MinioFileStorage storage(String bucket) {
        return new MinioFileStorage(new MinioProperties(MINIO.endpoint(), MinioTestContainer.ACCESS_KEY,
                MinioTestContainer.SECRET_KEY, bucket));
    }

    @Test
    void createsTheBucketOnStartup() throws Exception {
        storage("fresh-bucket");
        MinioClient client = MinioClient.builder().endpoint(MINIO.endpoint())
                .credentials(MinioTestContainer.ACCESS_KEY, MinioTestContainer.SECRET_KEY).build();
        assertThat(client.bucketExists(BucketExistsArgs.builder().bucket("fresh-bucket").build())).isTrue();
    }

    @Test
    void storesReadsAndDeletesObjects() {
        MinioFileStorage storage = storage("files");
        byte[] content = "%PDF-1.7 hello".getBytes(StandardCharsets.UTF_8);
        String key = storage.put(content);

        assertThat(key).matches("[0-9a-f-]{36}");
        assertThat(storage.exists(key)).isTrue();
        assertThat(storage.read(key)).isEqualTo(content);

        storage.delete(key);
        assertThat(storage.exists(key)).isFalse();
        assertThatThrownBy(() -> storage.read(key))
                .isInstanceOf(StorageException.class).hasMessageContaining("not found");
    }

    @Test
    void everyPutGetsItsOwnKey() {
        MinioFileStorage storage = storage("files");
        assertThat(storage.put(new byte[] {1})).isNotEqualTo(storage.put(new byte[] {1}));
    }

    @Test
    void refusesKeysItDidNotGenerate() {
        MinioFileStorage storage = storage("files");
        assertThatThrownBy(() -> storage.read("../other-bucket/secret")).isInstanceOf(StorageException.class)
                .hasMessage("Invalid storage key");
        assertThatThrownBy(() -> storage.exists("ab/" + UUID.randomUUID())).isInstanceOf(StorageException.class);
    }

    @Test
    void wrongCredentialsFailAtStartupWithAStorageError() {
        MinioProperties wrong = new MinioProperties(MINIO.endpoint(), "nobody", "wrong-secret", "files");
        assertThatThrownBy(() -> new MinioFileStorage(wrong))
                .isInstanceOf(StorageException.class).hasMessageContaining("Cannot reach MinIO bucket");
    }

    @Test
    void incompleteConfigurationIsRejectedClearly() {
        MinioProperties missing = new MinioProperties("http://localhost:9000", "", "", "files");
        assertThatThrownBy(() -> new MinioFileStorage(missing))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("MINIO_ACCESS_KEY");
        assertThat(new MinioProperties("e", "k", "very-secret", "b").toString()).doesNotContain("very-secret");
    }
}
