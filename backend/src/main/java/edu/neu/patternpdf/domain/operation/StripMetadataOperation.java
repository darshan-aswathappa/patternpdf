package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.metadata.MetadataStripVisitor;
import edu.neu.patternpdf.domain.operation.metadata.PdfElements;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method + Visitor - Role: ConcreteClass, and client of the
 * strip visitor
 * Why: Supplies only {@code process}: it sends a {@link MetadataStripVisitor}
 * over the document and lets the
 * template save the clean copy.
 */
public class StripMetadataOperation extends AbstractPdfOperation {

    public static final String TYPE = "strip-metadata";

    public StripMetadataOperation(PdfEngine engine, FileStorage storage) {
        super(engine, storage);
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        super.validateInputs(ctx);
        if (ctx.inputs().size() != 1) {
            throw new OperationException("Strip Metadata works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PdfElements.accept(docs.get(0), new MetadataStripVisitor());
        return docs;
    }
}
