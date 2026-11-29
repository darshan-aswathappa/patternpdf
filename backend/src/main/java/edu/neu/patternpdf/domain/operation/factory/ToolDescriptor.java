package edu.neu.patternpdf.domain.operation.factory;

import java.util.List;

/** Describes a tool for the UI: what it accepts and which options form to render. */
public record ToolDescriptor(String type, String name, String description, InputKind inputKind, int minInputs,
                             int maxInputs, List<OptionDescriptor> options) {

    public ToolDescriptor {
        options = List.copyOf(options);
        if (minInputs < 1 || maxInputs < minInputs) {
            throw new IllegalArgumentException("Invalid input bounds for " + type);
        }
    }

    /** Kind of input file a tool accepts. */
    public enum InputKind { PDF, IMAGE }
}
