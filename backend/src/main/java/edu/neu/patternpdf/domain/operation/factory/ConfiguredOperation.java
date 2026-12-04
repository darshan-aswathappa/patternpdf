package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Factory output: the operation, its validated typed options, and the normalized raw options. Use
 * {@link #persistableOptions()} for anything that is stored or shown, because it leaves out passwords.
 */
public record ConfiguredOperation(PdfOperation operation, OperationOptions options, ToolDescriptor descriptor,
                                  Map<String, Object> normalizedOptions) {

    public ConfiguredOperation {
        normalizedOptions = Map.copyOf(normalizedOptions);
    }

    /** The normalized options without secret values, safe to save on the job row and return to clients. */
    public Map<String, Object> persistableOptions() {
        Set<String> secrets = descriptor.secretOptionNames();
        if (secrets.isEmpty()) {
            return normalizedOptions;
        }
        Map<String, Object> safe = new LinkedHashMap<>(normalizedOptions);
        safe.keySet().removeAll(secrets);
        return Map.copyOf(safe);
    }
}
