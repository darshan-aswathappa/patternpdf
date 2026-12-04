package edu.neu.patternpdf.domain.operation.strategy;

/**
 * Pattern: Strategy — Role: ConcreteStrategy
 * Why: Prints just the number, e.g. {@code 7}.
 */
public final class PlainNumberFormat implements PageNumberFormatStrategy {

    @Override
    public PageNumberFormat format() {
        return PageNumberFormat.NUMBER;
    }

    @Override
    public String label(int number, int last) {
        return Integer.toString(number);
    }
}
