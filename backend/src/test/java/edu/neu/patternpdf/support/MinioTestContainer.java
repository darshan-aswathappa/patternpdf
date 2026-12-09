package edu.neu.patternpdf.support;

import java.time.Duration;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

/** A throwaway MinIO server (same image as docker-compose). */
public final class MinioTestContainer extends GenericContainer<MinioTestContainer> {

    public static final String ACCESS_KEY = "test-access";
    public static final String SECRET_KEY = "test-secret-key";
    private static final int PORT = 9000;

    public MinioTestContainer() {
        super(DockerImageName.parse("bitnamilegacy/minio:2025.5.24"));
        withEnv("MINIO_ROOT_USER", ACCESS_KEY);
        withEnv("MINIO_ROOT_PASSWORD", SECRET_KEY);
        withExposedPorts(PORT);
        waitingFor(Wait.forHttp("/minio/health/live").forPort(PORT).withStartupTimeout(Duration.ofMinutes(2)));
    }

    public String endpoint() {
        return "http://" + getHost() + ":" + getMappedPort(PORT);
    }
}
