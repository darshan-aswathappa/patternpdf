package edu.neu.patternpdf.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.patternpdf.support.MetadataPdfs;
import edu.neu.patternpdf.support.TestPdfs;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Upload → job → download through the real HTTP layer, Postgres (Testcontainers) and thread pool. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PdfApiIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @TempDir
    static Path storageRoot;

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("patternpdf.storage.local-root", () -> storageRoot.toString());
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private final String clientId = UUID.randomUUID().toString();

    private byte[] download(String fileId) throws Exception {
        return mvc.perform(get("/api/files/{id}/download", fileId).header(ClientIds.HEADER, clientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
    }

    @Test
    void uploadMergeAndDownload() throws Exception {
        List<String> ids = upload(file("first.pdf", TestPdfs.withPages(2)), file("second.pdf", TestPdfs.withPages(3)));

        JsonNode job = submit("merge", ids, Map.of());
        assertThat(job.get("status").asText()).isIn("QUEUED", "PROCESSING", "COMPLETED");

        JsonNode done = awaitTerminal(job.get("id").asText());
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(done.get("progress").asInt()).isEqualTo(100);
        JsonNode output = done.get("outputFiles").get(0);
        assertThat(output.get("originalName").asText()).isEqualTo("first-merge.pdf");
        assertThat(output.get("pageCount").asInt()).isEqualTo(5);

        MvcResult download = mvc.perform(get("/api/files/{id}/download", output.get("id").asText())
                        .header(ClientIds.HEADER, clientId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn();
        assertThat(download.getResponse().getHeader("Content-Disposition")).contains("first-merge.pdf");
        assertThat(TestPdfs.pageCount(download.getResponse().getContentAsByteArray())).isEqualTo(5);
    }

    @Test
    void cancellingACompletedJobReturns409FromCompletedState() throws Exception {
        List<String> ids = upload(file("doc.pdf", TestPdfs.withPages(1)));
        String jobId = submit("rotate", ids, Map.of("angle", "90")).get("id").asText();
        assertThat(awaitTerminal(jobId).get("status").asText()).isEqualTo("COMPLETED");

        mvc.perform(post("/api/jobs/{id}/cancel", jobId).header(ClientIds.HEADER, clientId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Job has already completed, so it can no longer be cancelled"))
                .andExpect(jsonPath("$.jobStatus").value("COMPLETED"));
    }

    @Test
    void invalidUploadsAreRejectedBySpecificValidators() throws Exception {
        expectRejected(file("notes.pdf", "just text".getBytes()), "file-type");
        expectRejected(file("locked.pdf", TestPdfs.encrypted()), "encryption");
        expectRejected(file("broken.pdf", TestPdfs.corrupted()), "corruption");
    }

    @Test
    void failingJobReportsReason() throws Exception {
        List<String> ids = upload(file("short.pdf", TestPdfs.withPages(2)));
        String jobId = submit("split", ids, Map.of("mode", "RANGES", "ranges", "1,7")).get("id").asText();
        JsonNode done = awaitTerminal(jobId);
        assertThat(done.get("status").asText()).isEqualTo("FAILED");
        assertThat(done.get("errorMessage").asText()).contains("exceeds the document's 2 pages");
        assertThat(done.get("canRerun").asBoolean()).isTrue();
    }

    @Test
    void requestValidationErrors() throws Exception {
        List<String> ids = upload(file("one.pdf", TestPdfs.withPages(1)));
        postJob(Map.of("type", "merge", "inputFileIds", ids)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Merge PDFs needs between 2 and 50 file(s), got 1"));
        postJob(Map.of("type", "warp", "inputFileIds", ids)).andExpect(status().isBadRequest());
        postJob(Map.of("type", "compress", "inputFileIds", ids, "options", Map.of("level", "MAX")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid options"));
        postJob(Map.of("type", "compress", "inputFileIds", List.of(UUID.randomUUID().toString())))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/tools")).andExpect(status().isOk()).andExpect(jsonPath("$[*].type").value(
                org.hamcrest.Matchers.hasItems("merge", "split", "rotate", "compress", "pdf-to-images", "images-to-pdf")));
        mvc.perform(get("/api/jobs/{id}", UUID.randomUUID())).andExpect(status().isBadRequest());
    }

    @Test
    void filesAreScopedToTheirClient() throws Exception {
        String id = upload(file("mine.pdf", TestPdfs.withPages(1))).get(0);
        mvc.perform(get("/api/files/{id}/download", id).header(ClientIds.HEADER, UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void removePasswordUnlocksAnEncryptedUploadAndNeverEchoesThePassword() throws Exception {
        mvc.perform(multipart("/api/files").file(file("locked.pdf", TestPdfs.encrypted())).header(ClientIds.HEADER, clientId))
                .andExpect(status().isUnprocessableEntity());
        String body = mvc.perform(multipart("/api/files").file(file("locked.pdf", TestPdfs.encrypted()))
                        .param("allowEncrypted", "true").header(ClientIds.HEADER, clientId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].pageCount").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        List<String> ids = json.readTree(body).findValuesAsText("id");

        JsonNode job = submit("remove-password", ids, Map.of("password", "user"));
        assertThat(job.get("options").has("password")).isFalse();
        JsonNode done = awaitTerminal(job.get("id").asText());
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(done.get("options").has("password")).isFalse();
        byte[] unlocked = mvc.perform(get("/api/files/{id}/download", done.get("outputFiles").get(0).get("id").asText())
                        .header(ClientIds.HEADER, clientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(TestPdfs.pageCount(unlocked)).isEqualTo(1);
    }

    @Test
    void wrongPasswordFailsTheJobWithAClearMessage() throws Exception {
        String body = mvc.perform(multipart("/api/files").file(file("locked.pdf", TestPdfs.encrypted()))
                        .param("allowEncrypted", "true").header(ClientIds.HEADER, clientId))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode job = submit("remove-password", json.readTree(body).findValuesAsText("id"), Map.of("password", "nope"));
        JsonNode done = awaitTerminal(job.get("id").asText());
        assertThat(done.get("status").asText()).isEqualTo("FAILED");
        assertThat(done.get("errorMessage").asText()).isEqualTo("The password is incorrect");
    }

    @Test
    void extractTextReturnsAPlainTextDownload() throws Exception {
        List<String> ids = upload(file("notes.pdf", TestPdfs.withPages(2)));
        JsonNode done = awaitTerminal(submit("extract-text", ids, Map.of()).get("id").asText());
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        JsonNode output = done.get("outputFiles").get(0);
        assertThat(output.get("originalName").asText()).isEqualTo("notes-text.txt");
        String text = mvc.perform(get("/api/files/{id}/download", output.get("id").asText())
                        .header(ClientIds.HEADER, clientId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("text/plain")))
                .andReturn().getResponse().getContentAsString();
        assertThat(text).contains("Page 1").contains("Page 2");
    }

    @Test
    void organizeReordersRotatesAndDeletesPages() throws Exception {
        List<String> ids = upload(file("book.pdf", TestPdfs.withPages(4)));
        JsonNode done = awaitTerminal(submit("organize", ids, Map.of("plan", "3,1:90")).get("id").asText());
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        byte[] pdf = download(done.get("outputFiles").get(0).get("id").asText());
        assertThat(TestPdfs.pageCount(pdf)).isEqualTo(2);
        assertThat(TestPdfs.textOfPage(pdf, 1)).contains("Page 3");
        assertThat(TestPdfs.rotationOf(pdf, 2)).isEqualTo(90);

        mvc.perform(post("/api/jobs").header(ClientIds.HEADER, clientId).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("type", "organize", "inputFileIds", ids,
                                "options", Map.of("plan", "1:45")))))
                .andExpect(status().isBadRequest());
        JsonNode failed = awaitTerminal(submit("organize", ids, Map.of("plan", "9")).get("id").asText());
        assertThat(failed.get("status").asText()).isEqualTo("FAILED");
        assertThat(failed.get("errorMessage").asText()).contains("Page 9");
    }

    @Test
    void privacyScanReportsAndStripMetadataCleansThroughAPipeline() throws Exception {
        List<String> ids = upload(file("loaded.pdf", MetadataPdfs.fullyLoaded()));
        JsonNode scan = awaitTerminal(submit("scan-metadata", ids, Map.of()).get("id").asText());
        String report = new String(download(scan.get("outputFiles").get(0).get("id").asText()));
        assertThat(report).contains("Author: Ada Lovelace").contains("secret.txt");

        Map<String, Object> body = Map.of("inputFileIds", ids, "steps", List.of(
                Map.of("type", "strip-metadata"), Map.of("type", "scan-metadata")));
        String response = mvc.perform(post("/api/pipelines").header(ClientIds.HEADER, clientId)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        JsonNode done = awaitTerminal(json.readTree(response).get("id").asText());
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        String clean = new String(download(done.get("outputFiles").get(0).get("id").asText()));
        assertThat(clean).contains("nothing that Strip Metadata would remove");
    }

    @Test
    void fourStepPipelineProducesAProtectedPdf() throws Exception {
        List<String> ids = upload(file("a.pdf", TestPdfs.withPages(2)), file("b.pdf", TestPdfs.withPages(1)));
        Map<String, Object> body = Map.of("inputFileIds", ids, "steps", List.of(
                Map.of("type", "merge"),
                Map.of("type", "watermark", "options", Map.of("text", "DRAFT")),
                Map.of("type", "compress", "options", Map.of("level", "LIGHT")),
                Map.of("type", "encrypt", "options", Map.of("userPassword", "pw-123"))));
        String response = mvc.perform(post("/api/pipelines").header(ClientIds.HEADER, clientId)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.type").value("pipeline"))
                .andExpect(jsonPath("$.options.steps[3].type").value("encrypt"))
                .andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain("pw-123");

        JsonNode done = awaitTerminal(json.readTree(response).get("id").asText());
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(done.get("currentStep").asInt()).isEqualTo(4);
        assertThat(done.get("totalSteps").asInt()).isEqualTo(4);
        assertThat(done.get("stepType").asText()).isEqualTo("encrypt");
        byte[] pdf = mvc.perform(get("/api/files/{id}/download", done.get("outputFiles").get(0).get("id").asText())
                        .header(ClientIds.HEADER, clientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var doc = org.apache.pdfbox.Loader.loadPDF(pdf, "pw-123")) {
            assertThat(doc.isEncrypted()).isTrue();
            assertThat(doc.getNumberOfPages()).isEqualTo(3);
        }
    }

    @Test
    void invalidPipelineIsRejectedWithTheFailingStep() throws Exception {
        List<String> ids = upload(file("a.pdf", TestPdfs.withPages(1)));
        Map<String, Object> body = Map.of("inputFileIds", ids, "steps", List.of(
                Map.of("type", "extract-text"), Map.of("type", "compress")));
        mvc.perform(post("/api/pipelines").header(ClientIds.HEADER, clientId)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid pipeline"))
                .andExpect(jsonPath("$.step").value(2))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("must be the last step")));
    }

    @Test
    void eventStreamOfAFinishedJobSendsASnapshotAndCloses() throws Exception {
        List<String> ids = upload(file("doc.pdf", TestPdfs.withPages(1)));
        String jobId = submit("rotate", ids, Map.of("angle", "90")).get("id").asText();
        awaitTerminal(jobId);
        MvcResult started = mvc.perform(get("/api/jobs/{id}/events", jobId).param("clientId", clientId))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.request().asyncStarted())
                .andReturn();
        String stream = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .asyncDispatch(started))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Accel-Buffering", "no"))
                .andReturn().getResponse().getContentAsString();
        assertThat(stream).contains("event:snapshot").contains("\"status\":\"COMPLETED\"");
    }

    @Test
    void eventStreamIsScopedToTheClient() throws Exception {
        List<String> ids = upload(file("doc.pdf", TestPdfs.withPages(1)));
        String jobId = submit("rotate", ids, Map.of("angle", "90")).get("id").asText();
        mvc.perform(get("/api/jobs/{id}/events", jobId).param("clientId", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/jobs/{id}/events", jobId)).andExpect(status().isBadRequest());
    }

    @Test
    void runningTheSameJobTwiceIsServedFromTheCache() throws Exception {
        List<String> ids = upload(file("same.pdf", TestPdfs.withPages(3)));
        JsonNode first = awaitTerminal(submit("compress", ids, Map.of("level", "HEAVY")).get("id").asText());
        JsonNode second = awaitTerminal(submit("compress", ids, Map.of("level", "HEAVY")).get("id").asText());
        assertThat(first.get("cached").asBoolean()).isFalse();
        assertThat(second.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(second.get("cached").asBoolean()).isTrue();
        String firstFile = first.get("outputFiles").get(0).get("id").asText();
        String secondFile = second.get("outputFiles").get(0).get("id").asText();
        assertThat(secondFile).isNotEqualTo(firstFile);
        byte[] a = mvc.perform(get("/api/files/{id}/download", firstFile).header(ClientIds.HEADER, clientId))
                .andReturn().getResponse().getContentAsByteArray();
        byte[] b = mvc.perform(get("/api/files/{id}/download", secondFile).header(ClientIds.HEADER, clientId))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(b).isEqualTo(a);
    }

    @Test
    void historyListsTheClientsJobsNewestFirst() throws Exception {
        String otherClient = UUID.randomUUID().toString();
        List<String> ids = upload(file("h.pdf", TestPdfs.withPages(1)));
        String first = submit("rotate", ids, Map.of("angle", "90")).get("id").asText();
        awaitTerminal(first);
        String second = submit("compress", ids, Map.of()).get("id").asText();
        awaitTerminal(second);

        String body = mvc.perform(get("/api/history").header(ClientIds.HEADER, clientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> order = json.readTree(body).findValuesAsText("id");
        assertThat(order.indexOf(second)).isLessThan(order.indexOf(first));
        mvc.perform(get("/api/history").header(ClientIds.HEADER, otherClient))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/history").param("limit", "500").header(ClientIds.HEADER, clientId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rerunRepeatsASingleToolJob() throws Exception {
        List<String> ids = upload(file("r.pdf", TestPdfs.withPages(2)));
        String original = submit("rotate", ids, Map.of("angle", "270")).get("id").asText();
        awaitTerminal(original);

        String body = mvc.perform(post("/api/jobs/{id}/rerun", original).header(ClientIds.HEADER, clientId))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.rerunOf").value(original))
                .andExpect(jsonPath("$.options.angle").value("270"))
                .andReturn().getResponse().getContentAsString();
        JsonNode rerun = awaitTerminal(json.readTree(body).get("id").asText());
        assertThat(rerun.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(rerun.get("inputFileIds").get(0).asText()).isEqualTo(ids.get(0));
    }

    @Test
    void rerunRebuildsAPipelineAndAsksForItsPasswordAgain() throws Exception {
        List<String> ids = upload(file("p.pdf", TestPdfs.withPages(1)));
        Map<String, Object> pipeline = Map.of("inputFileIds", ids, "steps", List.of(
                Map.of("type", "rotate", "options", Map.of("angle", 90)),
                Map.of("type", "encrypt", "options", Map.of("userPassword", "first-pw"))));
        String created = mvc.perform(post("/api/pipelines").header(ClientIds.HEADER, clientId)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(pipeline)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.secretOptions[0].path").value("steps.1.userPassword"))
                .andExpect(jsonPath("$.secretOptions[0].required").value(true))
                .andReturn().getResponse().getContentAsString();
        String original = json.readTree(created).get("id").asText();
        awaitTerminal(original);

        mvc.perform(post("/api/jobs/{id}/rerun", original).header(ClientIds.HEADER, clientId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Step 2 (Encrypt PDF)")));
        mvc.perform(post("/api/jobs/{id}/rerun", original).header(ClientIds.HEADER, clientId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"secrets\":{\"angle\":\"180\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("This job has no password field 'angle'"));

        String body = mvc.perform(post("/api/jobs/{id}/rerun", original).header(ClientIds.HEADER, clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"secrets\":{\"steps.1.userPassword\":\"second-pw\"}}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.type").value("pipeline"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("second-pw");
        JsonNode rerun = awaitTerminal(json.readTree(body).get("id").asText());
        assertThat(rerun.get("status").asText()).isEqualTo("COMPLETED");
        byte[] pdf = mvc.perform(get("/api/files/{id}/download", rerun.get("outputFiles").get(0).get("id").asText())
                        .header(ClientIds.HEADER, clientId))
                .andReturn().getResponse().getContentAsByteArray();
        try (var doc = org.apache.pdfbox.Loader.loadPDF(pdf, "second-pw")) {
            assertThat(doc.isEncrypted()).isTrue();
            assertThat(doc.getPage(0).getRotation()).isEqualTo(90);
        }
    }

    @Test
    void rerunOfAnUnknownJobIsNotFound() throws Exception {
        mvc.perform(post("/api/jobs/{id}/rerun", UUID.randomUUID()).header(ClientIds.HEADER, clientId))
                .andExpect(status().isNotFound());
    }

    private void expectRejected(MockMultipartFile file, String validator) throws Exception {
        mvc.perform(multipart("/api/files").file(file).header(ClientIds.HEADER, clientId))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.validator").value(validator))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith(file.getOriginalFilename())));
    }

    private static MockMultipartFile file(String name, byte[] content) {
        return new MockMultipartFile("files", name, "application/pdf", content);
    }

    private List<String> upload(MockMultipartFile... files) throws Exception {
        var request = multipart("/api/files");
        for (MockMultipartFile f : files) {
            request.file(f);
        }
        String body = mvc.perform(request.header(ClientIds.HEADER, clientId)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).findValuesAsText("id");
    }

    private JsonNode submit(String type, List<String> ids, Map<String, Object> options) throws Exception {
        String body = postJob(Map.of("type", type, "inputFileIds", ids, "options", options))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    private org.springframework.test.web.servlet.ResultActions postJob(Map<String, Object> payload) throws Exception {
        return mvc.perform(post("/api/jobs").header(ClientIds.HEADER, clientId)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(payload)));
    }

    private JsonNode awaitTerminal(String jobId) throws Exception {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(30));
        while (Instant.now().isBefore(deadline)) {
            String body = mvc.perform(get("/api/jobs/{id}", jobId).header(ClientIds.HEADER, clientId))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            JsonNode job = json.readTree(body);
            if (List.of("COMPLETED", "FAILED", "CANCELLED").contains(job.get("status").asText())) {
                return job;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("job " + jobId + " did not finish in time");
    }
}
