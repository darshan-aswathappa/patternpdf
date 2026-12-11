package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.options.WatermarkOptions;
import edu.neu.patternpdf.domain.operation.strategy.WatermarkPositionStrategy;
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
 * Why: Supplies only the stamping step. Where the text lands on each page is
 * delegated to the injected
 * {@link WatermarkPositionStrategy}.
 */
public class WatermarkOperation extends AbstractPdfOperation {

    public static final String TYPE = "watermark";
    private static final float WATERMARK_GRAY = 0.5f;

    private final WatermarkOptions options;
    private final WatermarkPositionStrategy position;

    public WatermarkOperation(PdfEngine engine, FileStorage storage, WatermarkOptions options,
            WatermarkPositionStrategy position) {
        super(engine, storage);
        this.options = options;
        this.position = position;
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        super.validateInputs(ctx);
        if (ctx.inputs().size() != 1) {
            throw new OperationException("Watermark works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument doc = docs.get(0);
        Trace.step(Pattern.STRATEGY, "Tool with a swappable method", "WatermarkOperation.process",
                "Where the text goes on each page is decided by " + position.getClass().getSimpleName()
                        + ", so this tool needs no long if/else for the layouts.");
        float fontSize = options.fontSize();
        float textWidth = engine.textWidth(options.text(), fontSize, true);
        int pages = engine.pageCount(doc);
        for (int page = 1; page <= pages; page++) {
            ctx.progress().checkCancelled();
            PageBox box = engine.pageBox(doc, page);
            TextStamp stamp = new TextStamp(options.text(), fontSize, true, options.opacityFraction(), WATERMARK_GRAY,
                    position.place(box, textWidth, fontSize, options.rotation()));
            engine.stampText(doc, page, stamp);
        }
        return List.of(doc);
    }
}
