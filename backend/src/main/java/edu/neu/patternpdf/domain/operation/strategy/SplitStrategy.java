package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import java.util.List;

/**
 * Pattern: Strategy - Role: Strategy
 * Why: The split mode is picked at runtime; each strategy only decides which
 * page ranges become files.
 */
public interface SplitStrategy {

    /** Plans the output parts for a document with {@code pageCount} pages. */
    List<PageRange> plan(int pageCount);
}
