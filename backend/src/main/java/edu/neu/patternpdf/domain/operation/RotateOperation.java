package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.options.RotateOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageRangeParser;
import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass
 * Why: Supplies only the rotate step; the document is modified in place and
 * saved by the base class.
 */
public class RotateOperation extends AbstractPdfOperation {

    public static final String TYPE = "rotate";

    private final RotateOptions options;

    public RotateOperation(PdfEngine engine, FileStorage storage, RotateOptions options) {
        super(engine, storage);
        this.options = options;
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        super.validateInputs(ctx);
        if (ctx.inputs().size() != 1) {
            throw new OperationException("Rotate works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument doc = docs.get(0);
        int pageCount = engine.pageCount(doc);
        List<PageRange> selection = options.allPages()
                ? List.of(new PageRange(1, pageCount))
                : PageRangeParser.parse(options.pages(), pageCount);
        for (int page = 1; page <= pageCount; page++) {
            if (isSelected(selection, page)) {
                engine.rotatePage(doc, page, options.angle());
            }
        }
        return List.of(doc);
    }

    private static boolean isSelected(List<PageRange> selection, int page) {
        return selection.stream().anyMatch(range -> range.contains(page));
    }
}
