package edu.neu.patternpdf.domain.operation.factory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.patternpdf.domain.operation.PageNumbersOperation;
import edu.neu.patternpdf.domain.operation.WatermarkOperation;
import edu.neu.patternpdf.domain.operation.options.PageNumberOptions;
import edu.neu.patternpdf.domain.operation.options.WatermarkOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberFormat;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberPosition;
import edu.neu.patternpdf.domain.operation.strategy.WatermarkPosition;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

/** The Phase 2 stamping tools register through the unchanged factory. */
class StampingProvidersTest {

    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();

    private final PdfEngine engine = mock(PdfEngine.class);
    private final FileStorage storage = mock(FileStorage.class);
    private final OperationFactory factory = new OperationFactory(List.of(
            new PageNumbersOperationProvider(engine, storage),
            new WatermarkOperationProvider(engine, storage)),
            new OptionsBinder(new ObjectMapper(), VALIDATORS.getValidator()));

    @AfterAll
    static void close() {
        VALIDATORS.close();
    }

    @Test
    void toolsAreListedAfterThePhaseOneTools() {
        assertThat(factory.descriptors()).extracting(ToolDescriptor::type).containsExactly("watermark", "page-numbers");
    }

    @Test
    void watermarkBindsDefaultsFromTheDescriptor() {
        ConfiguredOperation configured = factory.create("watermark", Map.of("text", "DRAFT"));
        assertThat(configured.operation()).isInstanceOf(WatermarkOperation.class);
        assertThat(configured.options()).isEqualTo(new WatermarkOptions("DRAFT", 48, 30, 45, WatermarkPosition.DIAGONAL));
    }

    @Test
    void watermarkRequiresText() {
        assertThatThrownBy(() -> factory.create("watermark", Map.of()))
                .isInstanceOf(InvalidOptionsException.class).hasMessageContaining("text");
    }

    @Test
    void watermarkRejectsOutOfRangeOpacity() {
        assertThatThrownBy(() -> factory.create("watermark", Map.of("text", "x", "opacity", 150)))
                .isInstanceOf(InvalidOptionsException.class).hasMessageContaining("opacity");
    }

    @Test
    void pageNumbersBindPositionFormatAndStart() {
        ConfiguredOperation configured = factory.create("page-numbers",
                Map.of("position", "TOP_LEFT", "format", "N_OF_TOTAL", "startNumber", "4"));
        assertThat(configured.operation()).isInstanceOf(PageNumbersOperation.class);
        assertThat(configured.options()).isEqualTo(new PageNumberOptions(PageNumberPosition.TOP_LEFT,
                PageNumberFormat.N_OF_TOTAL, 4, 12));
    }

    @Test
    void pageNumbersRejectUnknownFormat() {
        assertThatThrownBy(() -> factory.create("page-numbers", Map.of("format", "ROMAN")))
                .isInstanceOf(InvalidOptionsException.class);
    }
}
