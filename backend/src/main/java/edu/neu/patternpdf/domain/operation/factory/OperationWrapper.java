package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.PdfOperation;

/**
 * Wraps a freshly created operation (decorators, caching proxy) before the factory hands it out. Because every
 * wrapper is a {@link PdfOperation}, callers never see the difference.
 */
@FunctionalInterface
public interface OperationWrapper {

    /** Leaves operations unwrapped. */
    OperationWrapper NONE = (operation, options) -> operation;

    PdfOperation wrap(PdfOperation operation, OperationOptions options);
}
