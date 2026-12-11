package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.strategy.ImageFormatStrategy;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass (also Strategy - Role:
 * Context)
 * Why: Overrides the {@code save} hook, because its output is images rather
 * than PDFs; encoding is
 * delegated to an {@link ImageFormatStrategy}.
 */
public class PdfToImagesOperation extends AbstractPdfOperation {

    public static final String TYPE = "pdf-to-images";

    private final ImageFormatStrategy format;
    private final int dpi;

    public PdfToImagesOperation(PdfEngine engine, FileStorage storage, ImageFormatStrategy format, int dpi) {
        super(engine, storage);
        this.format = format;
        this.dpi = dpi;
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        super.validateInputs(ctx);
        if (ctx.inputs().size() != 1) {
            throw new OperationException("PDF to Images works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        return docs;
    }

    @Override
    protected OperationResult save(List<PDDocument> outputs, OperationContext ctx) {
        PDDocument doc = outputs.get(0);
        int pages = engine.pageCount(doc);
        Trace.step(Pattern.STRATEGY, "Tool with a swappable method", "PdfToImagesOperation.save",
                "Each page is turned into an image by " + format.getClass().getSimpleName()
                        + ". JPG and PNG are interchangeable.");
        List<ZipPackager.Entry> images = new ArrayList<>(pages);
        for (int i = 0; i < pages; i++) {
            ctx.progress().checkCancelled();
            String name = String.format("%s-page-%03d.%s", ctx.baseName(), i + 1, format.extension());
            images.add(new ZipPackager.Entry(name, format.encode(engine.renderPage(doc, i, dpi))));
            ctx.progress().report(15 + (75 * (i + 1)) / pages);
        }
        if (images.size() == 1) {
            ZipPackager.Entry only = images.get(0);
            return OperationResult.of(store(only.content(), only.name(), format.contentType(), null));
        }
        String zipName = ctx.baseName() + "-" + format.extension() + ".zip";
        return OperationResult.of(store(ZipPackager.zip(images), zipName, ZipPackager.CONTENT_TYPE, null));
    }
}
