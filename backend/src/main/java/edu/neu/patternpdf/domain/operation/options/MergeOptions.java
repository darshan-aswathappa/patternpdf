package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;

/** Merge has no options: input order (as submitted) is the output order. */
public record MergeOptions() implements OperationOptions {
}
