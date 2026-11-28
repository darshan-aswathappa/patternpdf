package edu.neu.patternpdf.domain.operation.strategy;

/** User-facing split modes; each maps to one {@link SplitStrategy}. */
public enum SplitMode {
    EVERY_PAGE,
    RANGES,
    FIXED_SIZE
}
