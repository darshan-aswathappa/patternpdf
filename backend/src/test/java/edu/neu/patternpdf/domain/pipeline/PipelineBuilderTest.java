package edu.neu.patternpdf.domain.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import edu.neu.patternpdf.support.TestFactories;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PipelineBuilderTest {

    private final PdfEngine engine = mock(PdfEngine.class);
    private final FileStorage storage = mock(FileStorage.class);
    private final PipelineFactory pipelines = new PipelineFactory(TestFactories.factory(engine, storage), storage);
    private final List<UUID> twoFiles = List.of(UUID.randomUUID(), UUID.randomUUID());
    private final List<UUID> oneFile = List.of(UUID.randomUUID());

    private InvalidPipelineException rejection(PipelineBuilder builder) {
        try {
            builder.build();
        } catch (InvalidPipelineException e) {
            return e;
        }
        throw new AssertionError("pipeline was accepted");
    }

    @Test
    void buildsTheFourStepPipelineInOrder() {
        Pipeline pipeline = pipelines.builder().from(twoFiles)
                .then("merge", Map.of())
                .then("watermark", Map.of("text", "DRAFT"))
                .then("compress", Map.of("level", "HEAVY"))
                .then("encrypt", Map.of("userPassword", "pw"))
                .build();
        assertThat(pipeline.operation().type()).isEqualTo("pipeline");
        assertThat(pipeline.operation().children()).extracting(c -> c.operation().type())
                .containsExactly("merge", "watermark", "compress", "encrypt");
        assertThat(pipeline.inputFileIds()).isEqualTo(twoFiles);
        assertThat(pipeline.firstStep().type()).isEqualTo("merge");
        assertThat(pipeline.options().steps()).extracting(PipelineOptions.Step::type)
                .containsExactly("merge", "watermark", "compress", "encrypt");
    }

    @Test
    void storedStepOptionsAreNormalizedAndNeverContainPasswords() {
        Pipeline pipeline = pipelines.builder().from(oneFile)
                .then("compress", Map.of())
                .then("encrypt", Map.of("userPassword", "secret", "ownerPassword", "also-secret"))
                .build();
        Map<String, Object> stored = pipeline.options().toMap();
        assertThat(stored.toString()).doesNotContain("secret");
        assertThat(pipeline.options().steps().get(0).options()).containsEntry("level", "MEDIUM");
    }

    @Test
    void rejectsAStepAfterExtractText() {
        InvalidPipelineException e = rejection(pipelines.builder().from(oneFile)
                .then("extract-text", Map.of())
                .then("compress", Map.of()));
        assertThat(e.step()).isEqualTo(2);
        assertThat(e.getMessage()).isEqualTo("Step 2 (Compress PDF) cannot follow Extract Text: Extract Text "
                + "produces a text file, so Extract Text must be the last step");
    }

    @Test
    void rejectsAStepAfterAZipProducingTool() {
        InvalidPipelineException e = rejection(pipelines.builder().from(oneFile)
                .then("split", Map.of())
                .then("rotate", Map.of()));
        assertThat(e.getMessage()).contains("produces a ZIP archive").contains("must be the last step");
    }

    @Test
    void onlyRemovePasswordMayFollowEncrypt() {
        InvalidPipelineException e = rejection(pipelines.builder().from(oneFile)
                .then("encrypt", Map.of("userPassword", "pw"))
                .then("watermark", Map.of("text", "x")));
        assertThat(e.getMessage()).contains("password-protected PDF").contains("only Remove Password");

        Pipeline ok = pipelines.builder().from(oneFile)
                .then("encrypt", Map.of("userPassword", "pw"))
                .then("remove-password", Map.of("password", "pw"))
                .build();
        assertThat(ok.operation().children()).hasSize(2);
    }

    @Test
    void multiFileToolsCanOnlyComeFirst() {
        InvalidPipelineException e = rejection(pipelines.builder().from(oneFile)
                .then("rotate", Map.of())
                .then("merge", Map.of()));
        assertThat(e.getMessage()).contains("can only be the first step");
        assertThat(rejection(pipelines.builder().from(oneFile).then("compress", Map.of())
                .then("images-to-pdf", Map.of())).getMessage()).contains("cannot follow");
    }

    @Test
    void theFirstStepMustAcceptTheNumberOfFiles() {
        InvalidPipelineException e = rejection(pipelines.builder().from(oneFile).then("merge", Map.of()));
        assertThat(e.step()).isEqualTo(1);
        assertThat(e.getMessage()).isEqualTo("Step 1 (Merge PDFs) needs between 2 and 50 file(s), but the pipeline "
                + "starts with 1");
    }

    @Test
    void invalidOptionsAndUnknownToolsNameTheStep() {
        assertThat(rejection(pipelines.builder().from(oneFile).then("rotate", Map.of())
                .then("watermark", Map.of())).getMessage()).startsWith("Step 2 (Add Watermark): ").contains("text");
        assertThat(rejection(pipelines.builder().from(oneFile).then("teleport", Map.of())).getMessage())
                .isEqualTo("Step 1: unknown tool 'teleport'");
    }

    @Test
    void needsFilesAndBetweenOneAndTenSteps() {
        assertThat(rejection(pipelines.builder().then("rotate", Map.of())).getMessage()).contains("input file");
        assertThat(rejection(pipelines.builder().from(oneFile)).getMessage()).contains("at least one step");
        PipelineBuilder tooLong = pipelines.builder().from(oneFile);
        for (int i = 0; i <= PipelineBuilder.MAX_STEPS; i++) {
            tooLong.then("rotate", Map.of());
        }
        assertThat(rejection(tooLong).getMessage()).contains("at most 10 steps");
    }

    @Test
    void theBuiltPipelineIsImmutable() {
        Pipeline pipeline = pipelines.builder().from(oneFile).then("rotate", Map.of()).build();
        assertThatThrownBy(() -> pipeline.operation().children().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> pipeline.inputFileIds().clear()).isInstanceOf(UnsupportedOperationException.class);
    }
}
