package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.strategy.SplitStrategy;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass (also Strategy - Role:
 * Context)
 * Why: Supplies only the split step, and delegates "which pages go where" to a
 * {@link SplitStrategy}.
 */
public class SplitOperation extends AbstractPdfOperation {

    public static final String TYPE = "split";

    private final SplitStrategy strategy;

    public SplitOperation(PdfEngine engine, FileStorage storage, SplitStrategy strategy) {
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
            throw new OperationException("Split works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument source = docs.get(0);
        Trace.step(Pattern.STRATEGY, "Tool with a swappable method", "SplitOperation.process",
                "How to split is chosen at run time. " + strategy.getClass().getSimpleName()
                        + " works out which pages to cut.");
        List<PageRange> plan = strategy.plan(engine.pageCount(source));
        List<PDDocument> parts = new ArrayList<>(plan.size());
        for (int i = 0; i < plan.size(); i++) {
            ctx.progress().checkCancelled();
            parts.add(engine.extractPages(source, plan.get(i)));
            ctx.progress().report(15 + (60 * (i + 1)) / plan.size());
        }
        return parts;
    }
}
