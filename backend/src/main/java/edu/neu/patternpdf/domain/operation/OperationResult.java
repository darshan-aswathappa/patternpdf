package edu.neu.patternpdf.domain.operation;

import java.util.List;

/** The stored outputs produced by an operation. */
public record OperationResult(List<OutputArtifact> outputs) {

    public OperationResult {
        outputs = List.copyOf(outputs);
    }

    public static OperationResult of(OutputArtifact... outputs) {
        return new OperationResult(List.of(outputs));
    }
}
