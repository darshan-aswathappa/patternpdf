package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.options.PageNumberOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberFormatStrategy;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.pdf.PageBox;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.pdf.TextStamp;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass (also Strategy - Role:
 * Context)
 * Why: Supplies only the numbering step; the label text comes from the injected
 * {@link PageNumberFormatStrategy}.
 */
public class PageNumbersOperation extends AbstractPdfOperation {

    public static final String TYPE = "page-numbers";
    private static final float OPAQUE = 1f;
    private static final float BLACK = 0f;

    private final PageNumberOptions options;
    private final PageNumberFormatStrategy format;

    public PageNumbersOperation(PdfEngine engine, FileStorage storage, PageNumberOptions options,
            PageNumberFormatStrategy format) {
        super(engine, storage);
        this.options = options;
        this.format = format;
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        super.validateInputs(ctx);
        if (ctx.inputs().size() != 1) {
            throw new OperationException("Page numbers work on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument doc = docs.get(0);
        Trace.step(Pattern.STRATEGY, "Tool with a swappable method", "PageNumbersOperation.process",
                "The wording of each page number comes from " + format.getClass().getSimpleName()
                        + ", which can be swapped for another style.");
        int pages = engine.pageCount(doc);
        int last = options.startNumber() + pages - 1;
        float fontSize = options.fontSize();
        for (int page = 1; page <= pages; page++) {
            ctx.progress().checkCancelled();
            String label = format.label(options.startNumber() + page - 1, last);
            PageBox box = engine.pageBox(doc, page);
            float width = engine.textWidth(label, fontSize, false);
            TextStamp stamp = new TextStamp(label, fontSize, false, OPAQUE, BLACK,
                    List.of(options.position().place(box, width)));
            engine.stampText(doc, page, stamp);
        }
        return List.of(doc);
    }
}
