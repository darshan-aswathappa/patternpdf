package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass
 * Why: Only supplies the merge step; loading, saving and closing come from
 * {@link AbstractPdfOperation}.
 */
public class MergeOperation extends AbstractPdfOperation {

    public static final String TYPE = "merge";

    public MergeOperation(PdfEngine engine, FileStorage storage) {
        super(engine, storage);
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        super.validateInputs(ctx);
        if (ctx.inputs().size() < 2) {
            throw new OperationException("Merge needs at least two PDF files");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument merged = engine.createDocument();
        try {
            for (int i = 0; i < docs.size(); i++) {
                ctx.progress().checkCancelled();
                engine.appendDocument(merged, docs.get(i));
                ctx.progress().report(15 + (60 * (i + 1)) / docs.size());
            }
            return List.of(merged);
        } catch (RuntimeException e) {
            closeQuietly(merged);
            throw e;
        }
    }

    private static void closeQuietly(PDDocument doc) {
        try {
            doc.close();
        } catch (java.io.IOException ignored) {
            // the processing failure is what matters
        }
    }
}
