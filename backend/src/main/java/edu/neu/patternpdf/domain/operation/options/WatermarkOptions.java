package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.strategy.WatermarkPosition;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Pattern: Builder - Role: Product (built by {@link Builder})
 * Why: A watermark has five settings and most callers only care about the text.
 * The builder fills in
 * sensible defaults and produces an immutable record; Bean Validation still
 * guards values bound from JSON.
 *
 * @param opacity  percent, 5–100
 * @param rotation degrees counter-clockwise; ignored by the diagonal layout
 */
public record WatermarkOptions(
        @NotBlank @Size(max = WatermarkOptions.MAX_TEXT_LENGTH) String text,
        @NotNull @Min(8) @Max(200) Integer fontSize,
        @NotNull @Min(5) @Max(100) Integer opacity,
        @NotNull @Min(0) @Max(359) Integer rotation,
        @NotNull WatermarkPosition position) implements OperationOptions {

    public static final int MAX_TEXT_LENGTH = 100;
    public static final int DEFAULT_FONT_SIZE = 48;
    public static final int DEFAULT_OPACITY = 30;
    public static final int DEFAULT_ROTATION = 45;

    public static Builder builder() {
        return new Builder();
    }

    /** Opacity as the 0–1 fraction the PDF engine expects. */
    public float opacityFraction() {
        return opacity / 100f;
    }

    /**
     * Pattern: Builder - Role: Builder
     * Why: Readable, order-independent construction with defaults, e.g.
     * {@code WatermarkOptions.builder().text("DRAFT").position(TILED).build()}.
     */
    public static final class Builder {

        private String text;
        private int fontSize = DEFAULT_FONT_SIZE;
        private int opacity = DEFAULT_OPACITY;
        private int rotation = DEFAULT_ROTATION;
        private WatermarkPosition position = WatermarkPosition.CENTER;

        private Builder() {
        }

        public Builder text(String value) {
            this.text = value;
            return this;
        }

        public Builder fontSize(int value) {
            this.fontSize = value;
            return this;
        }

        public Builder opacity(int value) {
            this.opacity = value;
            return this;
        }

        public Builder rotation(int value) {
            this.rotation = value;
            return this;
        }

        public Builder position(WatermarkPosition value) {
            this.position = value;
            return this;
        }

        /**
         * Builds the immutable options; fails fast on values the JSON path would also
         * reject.
         */
        public WatermarkOptions build() {
            if (text == null || text.isBlank()) {
                throw new IllegalStateException("Watermark text is required");
            }
            if (text.length() > MAX_TEXT_LENGTH) {
                throw new IllegalStateException("Watermark text is limited to " + MAX_TEXT_LENGTH + " characters");
            }
            return new WatermarkOptions(text, fontSize, opacity, rotation, position);
        }
    }
}
