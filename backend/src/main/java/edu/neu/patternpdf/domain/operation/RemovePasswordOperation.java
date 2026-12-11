package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.options.RemovePasswordOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass
 * Why: Overrides the {@code load} hook, because a protected PDF can only be
 * opened with its password. The
 * rest of the skeleton (save, cleanup, progress) is inherited.
 */
public class RemovePasswordOperation extends AbstractPdfOperation {

    public static final String TYPE = "remove-password";

    private final RemovePasswordOptions options;

    public RemovePasswordOperation(PdfEngine engine, FileStorage storage, RemovePasswordOptions options) {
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
            throw new OperationException("Remove Password works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> load(OperationContext ctx) {
        InputFile input = ctx.inputs().get(0);
        return List.of(engine.load(storage.read(input.storageKey()), options.password()));
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument doc = docs.get(0);
        engine.removeSecurity(doc);
        return List.of(doc);
    }
}
