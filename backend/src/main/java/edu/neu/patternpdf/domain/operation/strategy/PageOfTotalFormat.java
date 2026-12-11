package edu.neu.patternpdf.domain.operation.strategy;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Prints {@code 7 of 12}, where 12 is the number on the last page.
 */
public final class PageOfTotalFormat implements PageNumberFormatStrategy {

    @Override
    public PageNumberFormat format() {
        return PageNumberFormat.N_OF_TOTAL;
    }

    @Override
    public String label(int number, int last) {
        return number + " of " + last;
    }
}
