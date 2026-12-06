package edu.neu.patternpdf.domain.operation.factory;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Describes a tool for the UI: what it accepts and which options form to render. */
public record ToolDescriptor(String type, String name, String description, InputKind inputKind, int minInputs,
                             int maxInputs, List<OptionDescriptor> options) {

    public ToolDescriptor {
        options = List.copyOf(options);
        if (minInputs < 1 || maxInputs < minInputs) {
            throw new IllegalArgumentException("Invalid input bounds for " + type);
        }
    }

    /** Names of options whose values must never be stored (passwords). */
    public Set<String> secretOptionNames() {
        return options.stream().filter(OptionDescriptor::isSecret).map(OptionDescriptor::name)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Kind of input file a tool accepts. {@code PROTECTED_PDF} also accepts password-protected PDFs. */
    public enum InputKind { PDF, IMAGE, PROTECTED_PDF }
}
