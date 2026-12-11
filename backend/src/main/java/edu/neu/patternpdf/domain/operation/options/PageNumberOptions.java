package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberFormat;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberPosition;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Pattern: Builder - Role: Product (built by {@link Builder})
 * Why: Four optional settings with defaults; the builder keeps call sites short
 * and the record immutable.
 */
public record PageNumberOptions(
        @NotNull PageNumberPosition position,
        @NotNull PageNumberFormat format,
        @NotNull @Min(1) @Max(PageNumberOptions.MAX_START) Integer startNumber,
        @NotNull @Min(6) @Max(72) Integer fontSize) implements OperationOptions {

    public static final int MAX_START = 100_000;
    public static final int DEFAULT_FONT_SIZE = 12;

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Pattern: Builder - Role: Builder
     * Why: e.g.
     * {@code PageNumberOptions.builder().format(N_OF_TOTAL).startNumber(3).build()}.
     */
    public static final class Builder {

        private PageNumberPosition position = PageNumberPosition.BOTTOM_CENTER;
        private PageNumberFormat format = PageNumberFormat.NUMBER;
        private int startNumber = 1;
        private int fontSize = DEFAULT_FONT_SIZE;

        private Builder() {
        }

        public Builder position(PageNumberPosition value) {
            this.position = value;
            return this;
        }

        public Builder format(PageNumberFormat value) {
            this.format = value;
            return this;
        }

        public Builder startNumber(int value) {
            this.startNumber = value;
            return this;
        }

        public Builder fontSize(int value) {
            this.fontSize = value;
            return this;
        }

        public PageNumberOptions build() {
            if (startNumber < 1 || startNumber > MAX_START) {
                throw new IllegalStateException("Starting number must be between 1 and " + MAX_START);
            }
            return new PageNumberOptions(position, format, startNumber, fontSize);
        }
    }
}
