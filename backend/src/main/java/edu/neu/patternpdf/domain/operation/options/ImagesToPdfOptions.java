package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.infrastructure.pdf.PageSize;
import jakarta.validation.constraints.NotNull;

/** Page size for the generated PDF. */
public record ImagesToPdfOptions(@NotNull PageSize pageSize) implements OperationOptions {
}
