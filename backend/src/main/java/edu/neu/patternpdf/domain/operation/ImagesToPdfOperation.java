package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.infrastructure.pdf.PageSize;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass
 * Why: Overrides the {@code validateInputs} and {@code load} hooks because its
 * inputs are images,
 * yet still inherits saving and cleanup unchanged.
 */
public class ImagesToPdfOperation extends AbstractPdfOperation {

    public static final String TYPE = "images-to-pdf";
    public static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");

    private final PageSize pageSize;

    public ImagesToPdfOperation(PdfEngine engine, FileStorage storage, PageSize pageSize) {
        super(engine, storage);
        this.pageSize = pageSize;
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        if (ctx.inputs().isEmpty()) {
            throw new OperationException("Images to PDF needs at least one image");
        }
        for (InputFile input : ctx.inputs()) {
            if (!IMAGE_TYPES.contains(input.contentType())) {
                throw new OperationException(
                        "Images to PDF only accepts JPG or PNG files, got " + input.originalName());
            }
        }
    }

    /** No PDFs to parse - the images are read in {@link #process}. */
    @Override
    protected List<PDDocument> load(OperationContext ctx) {
        return List.of();
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        List<byte[]> images = new ArrayList<>(ctx.inputs().size());
        for (InputFile input : ctx.inputs()) {
            ctx.progress().checkCancelled();
            images.add(storage.read(input.storageKey()));
        }
        return List.of(engine.imagesToPdf(images, pageSize));
    }
}
