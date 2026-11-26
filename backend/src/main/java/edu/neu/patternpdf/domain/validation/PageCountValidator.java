package edu.neu.patternpdf.domain.validation;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;

/**
 * Pattern: Chain of Responsibility — Role: ConcreteHandler
 * Why: Rejects PDFs with no pages, or more pages than the server is configured to process.
 */
public class PageCountValidator extends UploadValidator {

    private final PdfEngine engine;
    private final int maxPages;

    public PageCountValidator(PdfEngine engine, int maxPages) {
        this.engine = engine;
        this.maxPages = maxPages;
    }

    @Override
    protected void check(UploadCandidate candidate) {
        if (!candidate.isPdf()) {
            return;
        }
        int pages = candidate.inspection(engine).pageCount();
        if (pages < 1) {
            throw reject(candidate, "PDF has no pages");
        }
        if (pages > maxPages) {
            throw reject(candidate, "PDF has " + pages + " pages; the limit is " + maxPages);
        }
    }

    @Override
    public String name() {
        return "page-count";
    }
}
