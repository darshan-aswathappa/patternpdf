package edu.neu.patternpdf.domain.operation.factory;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Describes a tool for the UI: what it accepts, what it produces and which options form to render. The input
 * and output kinds also let {@code PipelineBuilder} decide which steps may follow each other.
 */
public record ToolDescriptor(String type, String name, String description, InputKind inputKind, int minInputs,
                             int maxInputs, List<OptionDescriptor> options, OutputKind outputKind) {

    public ToolDescriptor {
        options = List.copyOf(options);
        if (minInputs < 1 || maxInputs < minInputs) {
            throw new IllegalArgumentException("Invalid input bounds for " + type);
        }
        if (outputKind == null) {
            throw new IllegalArgumentException("Output kind is required for " + type);
        }
    }

    /** A tool that produces a single regular PDF. */
    public ToolDescriptor(String type, String name, String description, InputKind inputKind, int minInputs,
                          int maxInputs, List<OptionDescriptor> options) {
        this(type, name, description, inputKind, minInputs, maxInputs, options, OutputKind.PDF);
    }

    /** Names of options whose values must never be stored (passwords). */
    public Set<String> secretOptionNames() {
        return options.stream().filter(OptionDescriptor::isSecret).map(OptionDescriptor::name)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Kind of input file a tool accepts. {@code PROTECTED_PDF} also accepts password-protected PDFs. */
    public enum InputKind {
        PDF, IMAGE, PROTECTED_PDF;

        /** Whether a tool with this input kind can consume the output of a previous pipeline step. */
        public boolean accepts(OutputKind produced) {
            return switch (this) {
                case PDF -> produced == OutputKind.PDF;
                case PROTECTED_PDF -> produced == OutputKind.PDF || produced == OutputKind.PROTECTED_PDF;
                case IMAGE -> false;
            };
        }
    }

    /** Kind of file a tool produces. */
    public enum OutputKind {
        PDF("a PDF"),
        PROTECTED_PDF("a password-protected PDF"),
        ZIP("a ZIP archive"),
        TEXT("a text file");

        private final String label;

        OutputKind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }
}
