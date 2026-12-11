package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import java.util.ArrayList;
import java.util.List;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Chunks the document into files of N pages; the last chunk may be
 * shorter.
 */
public final class FixedSizeSplit implements SplitStrategy {

    private final int pagesPerFile;

    public FixedSizeSplit(int pagesPerFile) {
        if (pagesPerFile < 1) {
            throw new IllegalArgumentException("pagesPerFile must be at least 1");
        }
        this.pagesPerFile = pagesPerFile;
    }

    @Override
    public List<PageRange> plan(int pageCount) {
        List<PageRange> ranges = new ArrayList<>();
        for (int start = 1; start <= pageCount; start += pagesPerFile) {
            ranges.add(new PageRange(start, Math.min(start + pagesPerFile - 1, pageCount)));
        }
        return List.copyOf(ranges);
    }
}
