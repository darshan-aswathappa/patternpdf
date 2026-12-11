package edu.neu.patternpdf.api.trace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.patternpdf.api.ClientIds;
import edu.neu.patternpdf.support.TestPdfs;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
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
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** A demo job records, in order, where each design pattern did its work on the real code path. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PatternTraceIntegrationTest {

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

    @Test
    void aSingleToolJobTracesFacadeFactoryCommandStateTemplateAndObserver() throws Exception {
        List<String> ids = upload(TestPdfs.withPages(2), TestPdfs.withPages(3));
        String jobId = submitJob(ids, "merge", Map.of(), true);
        awaitTerminal(jobId);

        List<JsonNode> steps = trace(jobId);
        assertThat(patterns(steps)).contains("facade", "singleton", "factory", "decorator", "state", "command",
                "bridge", "template-method", "adapter", "observer");
        assertThat(patterns(steps)).doesNotContain("builder", "composite", "strategy");
        assertThat(steps).extracting(step -> step.get("seq").asInt())
                .isEqualTo(java.util.stream.IntStream.rangeClosed(1, steps.size()).boxed().toList());
        assertThat(steps.get(0).get("pattern").asText()).isEqualTo("facade");
        assertThat(sites(steps)).containsSubsequence("PdfFacade.submitJob", "OperationFactory.create", "Job.queue",
                "JobExecutor.submit", "QueuedState.start", "AbstractPdfOperation.apply", "ProcessingState.complete");
    }

    @Test
    void theWorkRunsOnADifferentThreadThanTheRequest() throws Exception {
        String jobId = submitJob(upload(TestPdfs.withPages(1)), "rotate", Map.of("angle", "90"), true);
        awaitTerminal(jobId);
        List<JsonNode> steps = trace(jobId);
        String requestThread = steps.get(0).get("thread").asText();
        JsonNode template = steps.stream().filter(s -> s.get("pattern").asText().equals("template-method"))
                .findFirst().orElseThrow();
        assertThat(template.get("thread").asText()).isNotEqualTo(requestThread);
    }

    @Test
    void aPipelineAddsBuilderCompositeAndStrategyAndFlyweight() throws Exception {
        List<String> ids = upload(TestPdfs.withPages(2));
        Map<String, Object> body = Map.of("inputFileIds", ids, "steps", List.of(
                Map.of("type", "rotate", "options", Map.of("angle", 90)),
                Map.of("type", "compress", "options", Map.of("level", "HEAVY"))));
        String created = mvc.perform(post("/api/pipelines").header(ClientIds.HEADER, clientId)
                        .header(DemoTraceFilter.HEADER, "true")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String jobId = json.readTree(created).get("id").asText();
        awaitTerminal(jobId);

        List<JsonNode> steps = trace(jobId);
        assertThat(patterns(steps)).contains("builder", "composite", "strategy", "flyweight");
        assertThat(sites(steps)).containsSubsequence("PipelineBuilder.then", "PipelineBuilder.build",
                "PipelineOperation.apply", "CompressOperation.process");
    }

    @Test
    void aRerunTracesThePrototypeAndSharesTheSameFlyweight() throws Exception {
        List<String> ids = upload(TestPdfs.withPages(2));
        String first = submitJob(ids, "compress", Map.of("level", "HEAVY"), true);
        awaitTerminal(first);
        String body = mvc.perform(post("/api/jobs/{id}/rerun", first).header(ClientIds.HEADER, clientId)
                        .header(DemoTraceFilter.HEADER, "true"))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String second = json.readTree(body).get("id").asText();
        awaitTerminal(second);

        List<JsonNode> rerun = trace(second);
        assertThat(patterns(rerun)).contains("prototype", "template-method");
        assertThat(patterns(trace(first))).doesNotContain("prototype");
        assertThat(flyweightDetail(first)).isEqualTo(flyweightDetail(second));
    }

    @Test
    void aTracedRunNeverShortCircuitsOnTheResultCache() throws Exception {
        List<String> ids = upload(TestPdfs.withPages(1));
        awaitTerminal(submitJob(ids, "rotate", Map.of("angle", "90"), false));
        String traced = submitJob(ids, "rotate", Map.of("angle", "90"), true);
        awaitTerminal(traced);
        assertThat(patterns(trace(traced))).contains("template-method");
    }

    @Test
    void jobsWithoutTheHeaderHaveNoTraceAndTheTraceIsPrivateToTheirClient() throws Exception {
        List<String> ids = upload(TestPdfs.withPages(1));
        String plain = submitJob(ids, "rotate", Map.of("angle", "180"), false);
        awaitTerminal(plain);
        assertThat(trace(plain)).isEmpty();

        String traced = submitJob(ids, "rotate", Map.of("angle", "270"), true);
        mvc.perform(get("/api/jobs/{id}/trace", traced).header(ClientIds.HEADER, UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void theTraceNeverContainsOptionValues() throws Exception {
        List<String> ids = upload(TestPdfs.withPages(1));
        String jobId = submitJob(ids, "encrypt", Map.of("userPassword", "s3cret-pw"), true);
        awaitTerminal(jobId);
        String raw = mvc.perform(get("/api/jobs/{id}/trace", jobId).header(ClientIds.HEADER, clientId))
                .andReturn().getResponse().getContentAsString();
        assertThat(raw).isNotEmpty().doesNotContain("s3cret-pw");
    }

    private String flyweightDetail(String jobId) throws Exception {
        return trace(jobId).stream().filter(s -> s.get("pattern").asText().equals("flyweight"))
                .map(s -> s.get("detail").asText()).findFirst().orElseThrow();
    }

    private static List<String> patterns(List<JsonNode> steps) {
        return steps.stream().map(step -> step.get("pattern").asText()).distinct().toList();
    }

    private static List<String> sites(List<JsonNode> steps) {
        return steps.stream().map(step -> step.get("site").asText()).toList();
    }

    private List<JsonNode> trace(String jobId) throws Exception {
        String body = mvc.perform(get("/api/jobs/{id}/trace", jobId).header(ClientIds.HEADER, clientId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<JsonNode> steps = new ArrayList<>();
        json.readTree(body).forEach(steps::add);
        return steps;
    }

    private String submitJob(List<String> ids, String type, Map<String, Object> options, boolean demo)
            throws Exception {
        var request = post("/api/jobs").header(ClientIds.HEADER, clientId).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("type", type, "inputFileIds", ids, "options", options)));
        if (demo) {
            request = request.header(DemoTraceFilter.HEADER, "true");
        }
        String body = mvc.perform(request).andExpect(status().isAccepted()).andReturn().getResponse()
                .getContentAsString();
        return json.readTree(body).get("id").asText();
    }

    private List<String> upload(byte[]... pdfs) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/files");
        for (int i = 0; i < pdfs.length; i++) {
            request.file(new MockMultipartFile("files", "doc" + i + ".pdf", "application/pdf", pdfs[i]));
        }
        String body = mvc.perform(request.header(ClientIds.HEADER, clientId)).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString();
        return json.readTree(body).findValuesAsText("id");
    }

    private void awaitTerminal(String jobId) throws Exception {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(20));
        while (Instant.now().isBefore(deadline)) {
            String body = mvc.perform(get("/api/jobs/{id}", jobId).header(ClientIds.HEADER, clientId))
                    .andReturn().getResponse().getContentAsString();
            String status = json.readTree(body).get("status").asText();
            if (status.equals("COMPLETED") || status.equals("FAILED") || status.equals("CANCELLED")) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Job " + jobId + " did not finish");
    }
}
