package edu.neu.patternpdf.domain.operation.strategy;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Prints {@code Page 7}.
 */
public final class PageLabelFormat implements PageNumberFormatStrategy {

    @Override
    public PageNumberFormat format() {
        return PageNumberFormat.PAGE_N;
    }

    @Override
    public String label(int number, int last) {
        return "Page " + number;
    }
}
