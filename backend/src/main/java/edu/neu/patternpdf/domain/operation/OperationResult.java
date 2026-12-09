package edu.neu.patternpdf.domain.operation;

import java.util.List;

/** The stored outputs produced by an operation; {@code cached} is true when they came from the result cache. */
public record OperationResult(List<OutputArtifact> outputs, boolean cached) {

    public OperationResult {
        outputs = List.copyOf(outputs);
    }

    public OperationResult(List<OutputArtifact> outputs) {
        this(outputs, false);
    }

    public static OperationResult of(OutputArtifact... outputs) {
        return new OperationResult(List.of(outputs));
    }
}
