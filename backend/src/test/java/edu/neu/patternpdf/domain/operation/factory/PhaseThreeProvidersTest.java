package edu.neu.patternpdf.domain.operation.factory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.patternpdf.domain.operation.OrganizeOperation;
import edu.neu.patternpdf.domain.operation.ScanMetadataOperation;
import edu.neu.patternpdf.domain.operation.StripMetadataOperation;
import edu.neu.patternpdf.domain.operation.options.OrganizeOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

/** The Phase 3 tools register through the unchanged factory. */
class PhaseThreeProvidersTest {

    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();

    private final PdfEngine engine = mock(PdfEngine.class);
    private final FileStorage storage = mock(FileStorage.class);
    private final OperationFactory factory = new OperationFactory(List.of(
            new StripMetadataOperationProvider(engine, storage),
            new OrganizeOperationProvider(engine, storage),
            new ScanMetadataOperationProvider(engine, storage)),
            new OptionsBinder(new ObjectMapper(), VALIDATORS.getValidator()));

    @AfterAll
    static void close() {
        VALIDATORS.close();
    }

    @Test
    void toolsAreListedInDisplayOrder() {
        assertThat(factory.descriptors()).extracting(ToolDescriptor::type)
                .containsExactly("organize", "scan-metadata", "strip-metadata");
    }

    @Test
    void organizeBindsThePlan() {
        ConfiguredOperation configured = factory.create("organize", Map.of("plan", "2:90,1"));
        assertThat(configured.operation()).isInstanceOf(OrganizeOperation.class);
        assertThat(configured.options()).isEqualTo(new OrganizeOptions("2:90,1"));
    }

    @Test
    void organizeRejectsAMissingOrMalformedPlan() {
        assertThatThrownBy(() -> factory.create("organize", Map.of()))
                .isInstanceOf(InvalidOptionsException.class).hasMessageContaining("plan");
        assertThatThrownBy(() -> factory.create("organize", Map.of("plan", "1:45")))
                .isInstanceOf(InvalidOptionsException.class).hasMessageContaining("plan");
    }

    @Test
    void scanProducesTextAndStripProducesAPdf() {
        assertThat(factory.descriptor("scan-metadata").outputKind()).isEqualTo(ToolDescriptor.OutputKind.TEXT);
        assertThat(factory.descriptor("strip-metadata").outputKind()).isEqualTo(ToolDescriptor.OutputKind.PDF);
        assertThat(factory.create("scan-metadata", Map.of()).operation()).isInstanceOf(ScanMetadataOperation.class);
        assertThat(factory.create("strip-metadata", Map.of()).operation()).isInstanceOf(StripMetadataOperation.class);
    }
}
