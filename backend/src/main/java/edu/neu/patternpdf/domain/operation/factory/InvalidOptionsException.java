package edu.neu.patternpdf.domain.operation.factory;

import java.util.List;

/** Submitted options failed binding or bean validation. */
public class InvalidOptionsException extends RuntimeException {

    private final List<String> violations;

    public InvalidOptionsException(String type, List<String> violations) {
        super("Invalid options for '" + type + "': " + String.join("; ", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> violations() {
        return violations;
    }
}
