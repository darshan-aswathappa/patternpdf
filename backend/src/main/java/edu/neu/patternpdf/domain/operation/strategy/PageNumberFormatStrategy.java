package edu.neu.patternpdf.domain.operation.strategy;

/**
 * Pattern: Strategy - Role: Strategy
 * Why: The label printed on each page ({@code 1}, {@code Page 1},
 * {@code 1 of N}) is picked at runtime.
 * A new format is one new class, with no branching in the page-numbers
 * operation.
 */
public interface PageNumberFormatStrategy {

    PageNumberFormat format();

    /**
     * @param number the number to print on this page
     * @param last   the number printed on the last page
     */
    String label(int number, int last);
}
