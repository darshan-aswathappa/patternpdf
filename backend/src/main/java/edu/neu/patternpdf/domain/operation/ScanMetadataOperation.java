package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.metadata.MetadataReportVisitor;
import edu.neu.patternpdf.domain.operation.metadata.PdfElements;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method + Visitor - Role: ConcreteClass, and client of the
 * report visitor
 * Why: Overrides {@code save} to write a text report, like Extract Text; a
 * {@link MetadataReportVisitor} does the
 * reading, so this class does not know what kinds of elements a PDF has.
 */
public class ScanMetadataOperation extends AbstractPdfOperation {

    public static final String TYPE = "scan-metadata";

    public ScanMetadataOperation(PdfEngine engine, FileStorage storage) {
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
            throw new OperationException("Privacy Scan works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        return docs;
    }

    @Override
    protected OperationResult save(List<PDDocument> outputs, OperationContext ctx) {
        MetadataReportVisitor visitor = new MetadataReportVisitor();
        PdfElements.accept(outputs.get(0), visitor);
        byte[] report = visitor.report(ctx.baseName() + ".pdf").getBytes(StandardCharsets.UTF_8);
        return OperationResult.of(store(report, ctx.baseName() + "-privacy-report.txt",
                ExtractTextOperation.TEXT_PLAIN, null));
    }
}
