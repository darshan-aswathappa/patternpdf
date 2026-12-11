package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;

/** The privacy scan and strip tools have no options: they always look at every kind of hidden data. */
public record MetadataOptions() implements OperationOptions {
}
