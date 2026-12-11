package edu.neu.patternpdf.domain.operation.factory;

import static edu.neu.patternpdf.domain.operation.factory.OptionDescriptor.choice;

import edu.neu.patternpdf.domain.operation.ImagesToPdfOperation;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.ImagesToPdfOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the images→PDF tool and builds {@link ImagesToPdfOperation}s.
 */
@Component
public class ImagesToPdfOperationProvider implements OperationProvider<ImagesToPdfOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(ImagesToPdfOperation.TYPE, "Images to PDF",
            "Combine JPG/PNG images into one PDF, one image per page.", ToolDescriptor.InputKind.IMAGE, 1, 100,
            List.of(OptionDescriptor.select("pageSize", "Page size", "A4",
                    choice("A4", "A4"), choice("LETTER", "US Letter"), choice("FIT", "Fit to image"))));

    private final PdfEngine engine;
    private final FileStorage storage;

    public ImagesToPdfOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<ImagesToPdfOptions> optionsType() {
        return ImagesToPdfOptions.class;
    }

    @Override
    public PdfOperation create(ImagesToPdfOptions options) {
        return new ImagesToPdfOperation(engine, storage, options.pageSize());
    }
}
