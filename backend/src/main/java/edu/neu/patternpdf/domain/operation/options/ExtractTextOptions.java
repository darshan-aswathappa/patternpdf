package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageRangeParser;
import jakarta.validation.constraints.Pattern;

/** Optional page selection for Extract Text; blank means every page. */
public record ExtractTextOptions(
        @Pattern(regexp = "^$|" + PageRangeParser.SYNTAX, message = "must look like 1-3,5,8-10") String pages)
        implements OperationOptions {

    public boolean allPages() {
        return pages == null || pages.isBlank();
    }
}
