package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.strategy.CompressionLevel;
import jakarta.validation.constraints.NotNull;

/** Compression level selection. */
public record CompressOptions(@NotNull CompressionLevel level) implements OperationOptions {
}
