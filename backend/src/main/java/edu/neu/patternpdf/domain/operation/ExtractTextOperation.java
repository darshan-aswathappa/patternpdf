package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.options.ExtractTextOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageRangeParser;
import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass
 * Why: Overrides the {@code save} hook, because the output is a {@code .txt}
 * file rather than a PDF. Loading and
 * cleanup are inherited, so the document is still always closed.
 */
public class ExtractTextOperation extends AbstractPdfOperation {

    public static final String TYPE = "extract-text";
    public static final String TEXT_PLAIN = "text/plain";

    private final ExtractTextOptions options;

    public ExtractTextOperation(PdfEngine engine, FileStorage storage, ExtractTextOptions options) {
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
            throw new OperationException("Extract Text works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        return docs;
    }

    @Override
    protected OperationResult save(List<PDDocument> outputs, OperationContext ctx) {
        PDDocument doc = outputs.get(0);
        int pageCount = engine.pageCount(doc);
        List<PageRange> ranges = options.allPages()
                ? List.of(new PageRange(1, pageCount))
                : PageRangeParser.parse(options.pages(), pageCount);
        byte[] text = engine.extractText(doc, ranges).getBytes(StandardCharsets.UTF_8);
        return OperationResult.of(store(text, ctx.baseName() + "-text.txt", TEXT_PLAIN, null));
    }
}
