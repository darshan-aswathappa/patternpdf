package edu.neu.patternpdf.domain.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import edu.neu.patternpdf.domain.job.Job;
import edu.neu.patternpdf.domain.operation.factory.InvalidOptionsException;
import edu.neu.patternpdf.domain.operation.factory.OperationFactory;
import edu.neu.patternpdf.domain.operation.options.EncryptOptions;
import edu.neu.patternpdf.domain.operation.options.RotateOptions;
import edu.neu.patternpdf.domain.pipeline.InvalidPipelineException;
import edu.neu.patternpdf.domain.pipeline.PipelineFactory;
import edu.neu.patternpdf.domain.pipeline.PipelineOperation;
import edu.neu.patternpdf.domain.pipeline.PipelineOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import edu.neu.patternpdf.support.TestFactories;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CommandAssemblerTest {

    private final FileStorage storage = mock(FileStorage.class);
    private final OperationFactory factory = TestFactories.factory(mock(PdfEngine.class), storage);
    private final CommandAssembler assembler = new CommandAssembler(factory, new PipelineFactory(factory, storage));
    private final List<UUID> one = List.of(UUID.randomUUID());

    private static Job storedAs(CommandSpec spec) {
        return Job.queue("client", spec.type(), spec.options(), spec.inputFileIds(), Instant.now());
    }

    @Test
    void aSingleToolSpecSurvivesTheRoundTripThroughTheJobRow() {
        PreparedCommand first = assembler.prepare(CommandSpec.single("rotate", one, Map.of("angle", "180")), Map.of());
        CommandSpec readBack = CommandSpec.fromJob(storedAs(first.spec()));
        PreparedCommand rerun = assembler.prepare(readBack, Map.of());

        assertThat(readBack).isEqualTo(first.spec());
        assertThat(rerun.options()).isEqualTo(new RotateOptions(180, null)).isEqualTo(first.options());
        assertThat(rerun.operation().type()).isEqualTo("rotate");
        assertThat(rerun.inputTool().type()).isEqualTo("rotate");
    }

    @Test
    void aPipelineSpecSurvivesTheRoundTripThroughTheJobRow() {
        CommandSpec spec = CommandSpec.pipeline(List.of(UUID.randomUUID(), UUID.randomUUID()), List.of(
                new PipelineOptions.Step("merge", Map.of()),
                new PipelineOptions.Step("watermark", Map.of("text", "DRAFT")),
                new PipelineOptions.Step("compress", Map.of("level", "HEAVY"))));
        PreparedCommand first = assembler.prepare(spec, Map.of());
        CommandSpec readBack = CommandSpec.fromJob(storedAs(first.spec()));

        assertThat(readBack.isPipeline()).isTrue();
        assertThat(readBack.steps()).extracting(PipelineOptions.Step::type)
                .containsExactly("merge", "watermark", "compress");
        PreparedCommand rerun = assembler.prepare(readBack, Map.of());
        assertThat(rerun.operation()).isInstanceOf(PipelineOperation.class);
        assertThat(((PipelineOperation) rerun.operation()).children()).hasSize(3);
        assertThat(rerun.inputTool().type()).isEqualTo("merge");
    }

    @Test
    void storedSpecsNeverContainPasswords() {
        PreparedCommand prepared = assembler.prepare(CommandSpec.single("encrypt", one,
                Map.of("userPassword", "s3cret", "ownerPassword", "own3r")), Map.of());
        assertThat(prepared.spec().options()).doesNotContainKeys("userPassword", "ownerPassword");
        assertThat(prepared.options()).isEqualTo(new EncryptOptions("s3cret", "own3r", true, false));
    }

    @Test
    void reRunsNeedThePasswordAgain() {
        PreparedCommand first = assembler.prepare(CommandSpec.single("encrypt", one, Map.of("userPassword", "pw")),
                Map.of());
        CommandSpec readBack = CommandSpec.fromJob(storedAs(first.spec()));
        assertThatThrownBy(() -> assembler.prepare(readBack, Map.of()))
                .isInstanceOf(InvalidOptionsException.class).hasMessageContaining("userPassword");
        PreparedCommand rerun = assembler.prepare(readBack, Map.of("userPassword", "pw-again"));
        assertThat(((EncryptOptions) rerun.options()).userPassword()).isEqualTo("pw-again");
    }

    @Test
    void pipelineSecretsGoToTheirOwnStepOnly() {
        CommandSpec spec = CommandSpec.pipeline(one, List.of(
                new PipelineOptions.Step("encrypt", Map.of()),
                new PipelineOptions.Step("remove-password", Map.of())));
        assertThatThrownBy(() -> assembler.prepare(spec, Map.of()))
                .isInstanceOf(InvalidPipelineException.class).hasMessageStartingWith("Step 1 (Encrypt PDF)");
        PreparedCommand prepared = assembler.prepare(spec, Map.of("steps.0.userPassword", "a", "steps.1.password", "a"));
        assertThat(prepared.spec().steps()).allSatisfy(step -> assertThat(step.options())
                .doesNotContainKeys("userPassword", "password"));
    }

    @Test
    void describesThePasswordsARerunNeeds() {
        assertThat(assembler.secretFields(CommandSpec.single("encrypt", one, Map.of()))).containsExactly(
                new SecretField("userPassword", "Password", true),
                new SecretField("ownerPassword", "Owner password", false));
        assertThat(assembler.secretFields(CommandSpec.single("rotate", one, Map.of()))).isEmpty();

        CommandSpec pipeline = CommandSpec.pipeline(one, List.of(
                new PipelineOptions.Step("compress", Map.of()),
                new PipelineOptions.Step("encrypt", Map.of())));
        assertThat(assembler.secretFields(pipeline)).extracting(SecretField::path)
                .containsExactly("steps.1.userPassword", "steps.1.ownerPassword");
        assertThat(assembler.secretFields(pipeline).get(0).label()).isEqualTo("Step 2 (Encrypt PDF): Password");
    }

    @Test
    void unknownToolsHaveNoSecretsButCannotBeRebuilt() {
        CommandSpec gone = CommandSpec.single("retired-tool", one, Map.of());
        assertThat(assembler.secretFields(gone)).isEmpty();
        assertThatThrownBy(() -> assembler.prepare(gone, Map.of())).isInstanceOf(RuntimeException.class);
    }
}
