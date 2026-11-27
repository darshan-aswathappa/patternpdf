package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageRangeParser;
import edu.neu.patternpdf.domain.operation.strategy.SplitMode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Options for split; {@code ranges} is required for RANGES and {@code pagesPerFile} for FIXED_SIZE. */
public record SplitOptions(
        @NotNull SplitMode mode,
        @Pattern(regexp = PageRangeParser.SYNTAX, message = "must look like 1-3,5,8-10") String ranges,
        @Min(1) @Max(10_000) Integer pagesPerFile) implements OperationOptions {

    @AssertTrue(message = "ranges is required when mode is RANGES")
    public boolean isRangesPresentWhenNeeded() {
        return mode != SplitMode.RANGES || (ranges != null && !ranges.isBlank());
    }

    @AssertTrue(message = "pagesPerFile is required when mode is FIXED_SIZE")
    public boolean isPagesPerFilePresentWhenNeeded() {
        return mode != SplitMode.FIXED_SIZE || pagesPerFile != null;
    }
}
