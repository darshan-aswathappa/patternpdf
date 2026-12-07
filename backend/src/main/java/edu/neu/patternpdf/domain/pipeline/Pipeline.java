package edu.neu.patternpdf.domain.pipeline;

import edu.neu.patternpdf.domain.operation.factory.ToolDescriptor;
import java.util.List;
import java.util.UUID;

/**
 * The product of {@link PipelineBuilder}: the composite operation, the files it starts from, the steps as
 * persistable data (no passwords) and the first step's descriptor, which decides which inputs are valid.
 */
public record Pipeline(PipelineOperation operation, List<UUID> inputFileIds, PipelineOptions options,
                       ToolDescriptor firstStep) {

    public Pipeline {
        inputFileIds = List.copyOf(inputFileIds);
    }
}
