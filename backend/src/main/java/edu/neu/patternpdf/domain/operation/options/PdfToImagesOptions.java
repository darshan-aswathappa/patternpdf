package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.strategy.ImageFormat;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

/** Output image format and render resolution (72, 150 or 300 DPI). */
public record PdfToImagesOptions(@NotNull ImageFormat format, @NotNull Integer dpi) implements OperationOptions {

    private static final Set<Integer> SUPPORTED_DPI = Set.of(72, 150, 300);

    @AssertTrue(message = "dpi must be 72, 150 or 300")
    public boolean isDpiSupported() {
        return dpi == null || SUPPORTED_DPI.contains(dpi);
    }
}
