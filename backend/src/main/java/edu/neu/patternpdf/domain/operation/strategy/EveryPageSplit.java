package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: One output file per page.
 */
public final class EveryPageSplit implements SplitStrategy {

    @Override
    public List<PageRange> plan(int pageCount) {
        return IntStream.rangeClosed(1, pageCount).mapToObj(PageRange::single).toList();
    }
}
