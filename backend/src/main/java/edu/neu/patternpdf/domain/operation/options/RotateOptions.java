package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageRangeParser;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Set;

/** Rotation angle (90/180/270) and an optional page selection; blank pages means all pages. */
public record RotateOptions(
        @NotNull Integer angle,
        @Pattern(regexp = "^$|" + PageRangeParser.SYNTAX, message = "must look like 1-3,5,8-10") String pages)
        implements OperationOptions {

    private static final Set<Integer> ANGLES = Set.of(90, 180, 270);

    @AssertTrue(message = "angle must be 90, 180 or 270")
    public boolean isAngleSupported() {
        return angle == null || ANGLES.contains(angle);
    }

    public boolean allPages() {
        return pages == null || pages.isBlank();
    }
}
