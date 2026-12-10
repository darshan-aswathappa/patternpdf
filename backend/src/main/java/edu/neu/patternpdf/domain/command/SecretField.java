package edu.neu.patternpdf.domain.command;

/**
 * A password the user must type again to re-run a job, because secrets are never stored. {@code path} is the
 * option name for a single tool, or {@code steps.<index>.<name>} (0-based index) inside a pipeline.
 */
public record SecretField(String path, String label, boolean required) {
}
