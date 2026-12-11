package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.options.OrganizeOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass
 * Why: Reorders, rotates and deletes pages by supplying only {@code process}.
 * Because it extends the template, the
 * tool automatically works in pipelines, result caching, decorators and
 * history.
 */
public class OrganizeOperation extends AbstractPdfOperation {

    public static final String TYPE = "organize";

    private final OrganizeOptions options;

    public OrganizeOperation(PdfEngine engine, FileStorage storage, OrganizeOptions options) {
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
            throw new OperationException("Organize works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument source = docs.get(0);
        PagePlan plan = PagePlan.parse(options.plan(), engine.pageCount(source));
        PDDocument arranged = engine.selectPages(source, plan.pages());
        List<PagePlan.Entry> entries = plan.entries();
        List<PDDocument> result = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).rotation() != 0) {
                engine.rotatePage(arranged, i + 1, entries.get(i).rotation());
            }
        }
        result.add(arranged);
        return result;
    }
}
