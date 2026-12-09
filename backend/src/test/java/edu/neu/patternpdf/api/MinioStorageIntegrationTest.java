package edu.neu.patternpdf.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import edu.neu.patternpdf.infrastructure.storage.MinioFileStorage;
import edu.neu.patternpdf.support.MinioTestContainer;
import edu.neu.patternpdf.support.TestPdfs;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** With {@code patternpdf.storage.type=minio} the whole app runs on MinIO; nothing else is configured. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class MinioStorageIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final MinioTestContainer MINIO = new MinioTestContainer();

    @DynamicPropertySource
    static void minio(DynamicPropertyRegistry registry) {
        registry.add("patternpdf.storage.type", () -> "minio");
        registry.add("patternpdf.storage.minio.endpoint", MINIO::endpoint);
        registry.add("patternpdf.storage.minio.bucket", () -> "it-bucket");
        registry.add("patternpdf.storage.minio.access-key", () -> MinioTestContainer.ACCESS_KEY);
        registry.add("patternpdf.storage.minio.secret-key", () -> MinioTestContainer.SECRET_KEY);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private FileStorage storage;

    private final String clientId = UUID.randomUUID().toString();

    @Test
    void theMinioAdapterIsSelectedByConfiguration() {
        assertThat(storage).isInstanceOf(MinioFileStorage.class);
    }

    @Test
    void uploadMergeAndDownloadThroughMinio() throws Exception {
        var upload = multipart("/api/files")
                .file(new MockMultipartFile("files", "a.pdf", "application/pdf", TestPdfs.withPages(2)))
                .file(new MockMultipartFile("files", "b.pdf", "application/pdf", TestPdfs.withPages(1)));
        String uploaded = mvc.perform(upload.header(ClientIds.HEADER, clientId)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        List<String> ids = json.readTree(uploaded).findValuesAsText("id");

        String body = json.writeValueAsString(Map.of("type", "merge", "inputFileIds", ids));
        String submitted = mvc.perform(post("/api/jobs").header(ClientIds.HEADER, clientId)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        JsonNode done = await(json.readTree(submitted).get("id").asText());
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");

        byte[] merged = mvc.perform(get("/api/files/{id}/download", done.get("outputFiles").get(0).get("id").asText())
                        .header(ClientIds.HEADER, clientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(TestPdfs.pageCount(merged)).isEqualTo(3);
    }

    private JsonNode await(String jobId) throws Exception {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(30));
        while (Instant.now().isBefore(deadline)) {
            JsonNode job = json.readTree(mvc.perform(get("/api/jobs/{id}", jobId).header(ClientIds.HEADER, clientId))
                    .andReturn().getResponse().getContentAsString());
            if (List.of("COMPLETED", "FAILED", "CANCELLED").contains(job.get("status").asText())) {
                return job;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("job did not finish");
    }
}
