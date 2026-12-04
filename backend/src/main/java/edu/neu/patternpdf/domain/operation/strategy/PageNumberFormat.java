package edu.neu.patternpdf.domain.operation.strategy;

/** User-facing page-number formats; each maps to one {@link PageNumberFormatStrategy}. */
public enum PageNumberFormat {
    /** {@code 1}. */
    NUMBER,
    /** {@code Page 1}. */
    PAGE_N,
    /** {@code 1 of N}. */
    N_OF_TOTAL
}
