package edu.neu.patternpdf.domain.operation.factory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.neu.patternpdf.domain.operation.CompressOperation;
import edu.neu.patternpdf.domain.operation.ImagesToPdfOperation;
import edu.neu.patternpdf.domain.operation.MergeOperation;
import edu.neu.patternpdf.domain.operation.PdfToImagesOperation;
import edu.neu.patternpdf.domain.operation.RotateOperation;
import edu.neu.patternpdf.domain.operation.SplitOperation;
import edu.neu.patternpdf.domain.operation.options.CompressOptions;
import edu.neu.patternpdf.domain.operation.options.RotateOptions;
import edu.neu.patternpdf.domain.operation.options.SplitOptions;
import edu.neu.patternpdf.domain.operation.strategy.CompressionLevel;
import edu.neu.patternpdf.domain.operation.strategy.EveryPageSplit;
import edu.neu.patternpdf.domain.operation.strategy.FixedSizeSplit;
import edu.neu.patternpdf.domain.operation.strategy.RangeSplit;
import edu.neu.patternpdf.domain.operation.strategy.SplitMode;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

class OperationFactoryTest {

    private static final jakarta.validation.ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();

    private final PdfEngine engine = mock(PdfEngine.class);
    private final FileStorage storage = mock(FileStorage.class);
    private final Validator validator = VALIDATORS.getValidator();
    private final OperationFactory factory = new OperationFactory(List.of(
            new ImagesToPdfOperationProvider(engine, storage),
            new MergeOperationProvider(engine, storage),
            new SplitOperationProvider(engine, storage),
            new RotateOperationProvider(engine, storage),
            new CompressOperationProvider(engine, storage),
            new PdfToImagesOperationProvider(engine, storage)),
            new OptionsBinder(new ObjectMapper(), validator));

    @AfterAll
    static void close() {
        VALIDATORS.close();
    }

    @Test
    void listsAllSixToolsInDisplayOrder() {
        assertThat(factory.descriptors()).extracting(ToolDescriptor::type)
                .containsExactly("merge", "split", "rotate", "compress", "pdf-to-images", "images-to-pdf");
    }

    @Test
    void createsTheRightOperationForEachType() {
        assertThat(factory.create("merge", Map.of()).operation()).isInstanceOf(MergeOperation.class);
        assertThat(factory.create("split", Map.of()).operation()).isInstanceOf(SplitOperation.class);
        assertThat(factory.create("rotate", Map.of()).operation()).isInstanceOf(RotateOperation.class);
        assertThat(factory.create("compress", Map.of()).operation()).isInstanceOf(CompressOperation.class);
        assertThat(factory.create("pdf-to-images", Map.of()).operation()).isInstanceOf(PdfToImagesOperation.class);
        assertThat(factory.create("images-to-pdf", Map.of()).operation()).isInstanceOf(ImagesToPdfOperation.class);
    }

    @Test
    void appliesDescriptorDefaults() {
        ConfiguredOperation compress = factory.create("compress", Map.of());
        assertThat(compress.options()).isEqualTo(new CompressOptions(CompressionLevel.MEDIUM));
        assertThat(compress.normalizedOptions()).containsEntry("level", "MEDIUM");
    }

    @Test
    void bindsTypedOptionsFromStringsAndNumbers() {
        ConfiguredOperation rotate = factory.create("rotate", Map.of("angle", "180", "pages", "1-2"));
        assertThat(rotate.options()).isEqualTo(new RotateOptions(180, "1-2"));
        ConfiguredOperation split = factory.create("split", Map.of("mode", "FIXED_SIZE", "pagesPerFile", 3));
        assertThat(split.options()).isEqualTo(new SplitOptions(SplitMode.FIXED_SIZE, null, 3));
    }

    @Test
    void dropsOptionsHiddenByVisibleWhen() {
        ConfiguredOperation split = factory.create("split", Map.of("mode", "EVERY_PAGE", "ranges", "1-2"));
        assertThat(split.normalizedOptions()).containsOnlyKeys("mode");
    }

    @Test
    void picksSplitStrategyByMode() {
        assertThat(SplitOperationProvider.strategyFor(new SplitOptions(SplitMode.EVERY_PAGE, null, null)))
                .isInstanceOf(EveryPageSplit.class);
        assertThat(SplitOperationProvider.strategyFor(new SplitOptions(SplitMode.RANGES, "1", null)))
                .isInstanceOf(RangeSplit.class);
        assertThat(SplitOperationProvider.strategyFor(new SplitOptions(SplitMode.FIXED_SIZE, null, 2)))
                .isInstanceOf(FixedSizeSplit.class);
    }

    @Test
    void rejectsUnknownType() {
        assertThatThrownBy(() -> factory.create("teleport", Map.of()))
                .isInstanceOf(UnknownOperationException.class)
                .hasMessageContaining("teleport");
        assertThatThrownBy(() -> factory.create(null, Map.of())).isInstanceOf(UnknownOperationException.class);
    }

    @Test
    void rejectsInvalidOptionValues() {
        assertThatThrownBy(() -> factory.create("rotate", Map.of("angle", "45")))
                .isInstanceOfSatisfying(InvalidOptionsException.class,
                        e -> assertThat(e.violations()).anyMatch(v -> v.contains("90, 180 or 270")));
        assertThatThrownBy(() -> factory.create("compress", Map.of("level", "EXTREME")))
                .isInstanceOf(InvalidOptionsException.class);
        assertThatThrownBy(() -> factory.create("split", Map.of("mode", "RANGES")))
                .isInstanceOfSatisfying(InvalidOptionsException.class,
                        e -> assertThat(e.getMessage()).contains("ranges is required"));
        assertThatThrownBy(() -> factory.create("split", Map.of("mode", "RANGES", "ranges", "1-3;4")))
                .isInstanceOf(InvalidOptionsException.class);
        assertThatThrownBy(() -> factory.create("pdf-to-images", Map.of("dpi", "600")))
                .isInstanceOf(InvalidOptionsException.class);
    }

    @Test
    void rejectsUnknownOptionNames() {
        assertThatThrownBy(() -> factory.create("merge", Map.of("colour", "red")))
                .isInstanceOfSatisfying(InvalidOptionsException.class,
                        e -> assertThat(e.getMessage()).contains("unknown option 'colour'"));
    }

    @Test
    void rejectsDuplicateProviders() {
        OptionsBinder binder = new OptionsBinder(new ObjectMapper(), validator);
        List<OperationProvider<?>> duplicates = List.of(new MergeOperationProvider(engine, storage),
                new MergeOperationProvider(engine, storage));
        assertThatThrownBy(() -> new OperationFactory(duplicates, binder)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void descriptorsMatchTheUiContract() {
        ToolDescriptor split = factory.descriptor("split");
        assertThat(split.minInputs()).isEqualTo(1);
        assertThat(split.maxInputs()).isEqualTo(1);
        assertThat(split.options()).extracting(OptionDescriptor::name).containsExactly("mode", "ranges", "pagesPerFile");
        assertThat(split.options().get(1).visibleWhen()).isEqualTo(new OptionDescriptor.VisibleWhen("mode", "RANGES"));
        assertThat(factory.descriptor("images-to-pdf").inputKind()).isEqualTo(ToolDescriptor.InputKind.IMAGE);
        assertThat(factory.descriptor("merge").minInputs()).isEqualTo(2);
    }
}
