package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.strategy.CompressionStrategy;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass (also Strategy - Role:
 * Context)
 * Why: Delegates "how hard to compress" to the injected
 * {@link CompressionStrategy}; PDFBox's object-stream
 * compression on save shrinks the structure regardless of level.
 */
public class CompressOperation extends AbstractPdfOperation {

    public static final String TYPE = "compress";

    private final CompressionStrategy strategy;

    public CompressOperation(PdfEngine engine, FileStorage storage, CompressionStrategy strategy) {
        super(engine, storage);
        this.strategy = strategy;
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        super.validateInputs(ctx);
        if (ctx.inputs().size() != 1) {
            throw new OperationException("Compress works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument doc = docs.get(0);
        Trace.step(Pattern.STRATEGY, "Tool with a swappable method", "CompressOperation.process",
                "The compression level was chosen at run time, so the work is handed to "
                        + strategy.getClass().getSimpleName() + ". Light, medium and heavy are interchangeable.");
        strategy.compress(doc, engine);
        return List.of(doc);
    }
}
