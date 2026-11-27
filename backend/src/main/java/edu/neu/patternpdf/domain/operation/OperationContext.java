package edu.neu.patternpdf.domain.operation;

import java.util.List;
import java.util.Objects;

/**
 * Everything an operation needs for one run: input file references, the typed options it was built with,
 * the owning client and a progress callback.
 */
public record OperationContext(List<InputFile> inputs, OperationOptions options, String clientId,
                               ProgressReporter progress) {

    private static final int MAX_BASE_NAME = 80;

    public OperationContext {
        inputs = List.copyOf(inputs);
        Objects.requireNonNull(options, "options");
        Objects.requireNonNull(clientId, "clientId");
        progress = progress == null ? ProgressReporter.NO_OP : progress;
    }

    /** Same context with a different progress callback. */
    public OperationContext withProgress(ProgressReporter reporter) {
        return new OperationContext(inputs, options, clientId, reporter);
    }

    /** File-name stem derived from the first input, safe to use in download names. */
    public String baseName() {
        if (inputs.isEmpty()) {
            return "output";
        }
        String name = inputs.get(0).originalName();
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String safe = stem.replaceAll("[^A-Za-z0-9._-]+", "_").replaceAll("^[._]+", "");
        if (safe.isBlank()) {
            return "output";
        }
        return safe.length() > MAX_BASE_NAME ? safe.substring(0, MAX_BASE_NAME) : safe;
    }
}
