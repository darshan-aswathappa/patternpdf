package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import java.util.Map;

/** Factory output: the operation, its validated typed options, and the normalized raw options to persist. */
public record ConfiguredOperation(PdfOperation operation, OperationOptions options, ToolDescriptor descriptor,
                                  Map<String, Object> normalizedOptions) {

    public ConfiguredOperation {
        normalizedOptions = Map.copyOf(normalizedOptions);
    }
}
