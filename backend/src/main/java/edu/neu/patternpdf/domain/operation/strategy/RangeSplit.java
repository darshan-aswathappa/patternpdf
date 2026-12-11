package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import java.util.List;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: One output file per user-supplied range, e.g. {@code "1-3,5,8-10"}
 * produces three files.
 */
public final class RangeSplit implements SplitStrategy {

    private final String spec;

    public RangeSplit(String spec) {
        this.spec = spec;
    }

    @Override
    public List<PageRange> plan(int pageCount) {
        return PageRangeParser.parse(spec, pageCount);
    }
}
