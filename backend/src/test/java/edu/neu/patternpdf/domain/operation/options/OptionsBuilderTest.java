package edu.neu.patternpdf.domain.operation.options;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.strategy.PageNumberFormat;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberPosition;
import edu.neu.patternpdf.domain.operation.strategy.WatermarkPosition;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

class OptionsBuilderTest {

    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();
    private final Validator validator = VALIDATORS.getValidator();

    @AfterAll
    static void close() {
        VALIDATORS.close();
    }

    @Test
    void watermarkBuilderAppliesDefaults() {
        WatermarkOptions options = WatermarkOptions.builder().text("DRAFT").build();
        assertThat(options).isEqualTo(new WatermarkOptions("DRAFT", WatermarkOptions.DEFAULT_FONT_SIZE,
                WatermarkOptions.DEFAULT_OPACITY, WatermarkOptions.DEFAULT_ROTATION, WatermarkPosition.CENTER));
        assertThat(validator.validate(options)).isEmpty();
        assertThat(options.opacityFraction()).isEqualTo(0.3f);
    }

    @Test
    void watermarkBuilderOverridesEveryField() {
        WatermarkOptions options = WatermarkOptions.builder().text("SECRET").fontSize(20).opacity(80).rotation(10)
                .position(WatermarkPosition.TILED).build();
        assertThat(options).isEqualTo(new WatermarkOptions("SECRET", 20, 80, 10, WatermarkPosition.TILED));
    }

    @Test
    void watermarkBuilderRequiresText() {
        assertThatThrownBy(() -> WatermarkOptions.builder().build())
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("text is required");
        assertThatThrownBy(() -> WatermarkOptions.builder().text("x".repeat(101)).build())
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("100 characters");
    }

    @Test
    void watermarkValidationRejectsOutOfRangeValues() {
        WatermarkOptions bad = WatermarkOptions.builder().text("x").fontSize(2).opacity(0).rotation(400).build();
        assertThat(validator.validate(bad)).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("fontSize", "opacity", "rotation");
    }

    @Test
    void pageNumberBuilderAppliesDefaults() {
        PageNumberOptions options = PageNumberOptions.builder().build();
        assertThat(options).isEqualTo(new PageNumberOptions(PageNumberPosition.BOTTOM_CENTER, PageNumberFormat.NUMBER,
                1, PageNumberOptions.DEFAULT_FONT_SIZE));
        assertThat(validator.validate(options)).isEmpty();
    }

    @Test
    void pageNumberBuilderOverridesAndValidatesStart() {
        PageNumberOptions options = PageNumberOptions.builder().position(PageNumberPosition.TOP_RIGHT)
                .format(PageNumberFormat.N_OF_TOTAL).startNumber(5).fontSize(9).build();
        assertThat(options).isEqualTo(new PageNumberOptions(PageNumberPosition.TOP_RIGHT,
                PageNumberFormat.N_OF_TOTAL, 5, 9));
        assertThatThrownBy(() -> PageNumberOptions.builder().startNumber(0).build())
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Starting number");
    }
}
